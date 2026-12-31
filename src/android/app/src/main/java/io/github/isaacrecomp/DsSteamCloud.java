package io.github.isaacrecomp;

import in.dragonbra.javasteam.steam.handlers.steamcloud.AppFileChangeList;
import in.dragonbra.javasteam.steam.handlers.steamcloud.AppFileInfo;
import in.dragonbra.javasteam.steam.handlers.steamcloud.FileDownloadInfo;
import in.dragonbra.javasteam.steam.handlers.steamcloud.SteamCloud;
import java.util.Arrays;
import io.github.isaacrecomp.DsCloudSync.Remote;
import java.util.Collections;
import java.io.File;
import java.security.MessageDigest;
import in.dragonbra.javasteam.enums.EResult;
import okhttp3.RequestBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import static io.github.isaacrecomp.DsSteamSession.APP;
import static io.github.isaacrecomp.DsCloudReport.Step.*;
import static io.github.isaacrecomp.DsGameInstall.Problem;

/** Steam app 113200 only. The server must already have one recognized save. */
final class DsSteamCloud {
    private DsSteamCloud() {}

    static byte[] download(DsSteamSession session, OkHttpClient http) throws Exception {
        return read(session,http).bytes;
    }

    private static Remote read(DsSteamSession session,OkHttpClient http)throws Exception {
        DsCloudReport report=session.report;
        report.step=LIST;
        SteamCloud cloud=session.client.getHandler(SteamCloud.class);
        AppFileChangeList list=session.await(cloud.getAppFileListChange(APP));
        report.listed(list.getFiles().size(),list.isOnlyDelta());
        if(list.isOnlyDelta()) throw new Problem("Incomplete Steam Cloud listing. Retry.");
        AppFileInfo match=null;
        String path=null;
        for(AppFileInfo file:list.getFiles()) {
            if(file.getPersistState().getNumber()!=0) continue;
            report.step=FOLDER;
            int i=file.getPathPrefixIndex();
            if(i<0 || (i>=list.getPathPrefixes().size() && i!=0))
                throw new Problem("Unknown Steam Cloud folder.");
            String prefix=list.getPathPrefixes().isEmpty() ? "" : list.getPathPrefixes().get(i);
            String candidate=report.candidate(prefix,file.getFilename());
            if(candidate==null) continue;
            if(match!=null){
                report.step=MULTIPLE;
                throw new Problem("Multiple Steam saves found. Check the original game on PC.");
            }
            path=candidate;
            match=file;
        }
        if(report.ambiguous())throw new Problem("Another serial.txt is in an unsupported location.");
        if(match==null){
            report.missing();
            throw new Problem("No supported Steam save found.");
        }
        report.step=METADATA;
        int size=match.getRawFileSize();
        if(size<=0 || size>DsCloudSave.LIMIT || match.getShaFile().length!=20)
            throw new Problem("Steam Cloud save is empty or unsupported.");
        report.step=REQUEST;
        FileDownloadInfo info=session.await(cloud.clientFileDownload(APP,path));
        report.step=CHANGED;
        if(info.getAppID()!=APP || info.isExplicitDelete() || info.getEncrypted() ||
                info.getRawFileSize()!=size || !Arrays.equals(info.getShaFile(),match.getShaFile()) ||
                !info.getUseHttps() || !info.getUrlHost().matches("[A-Za-z0-9.-]+(:443)?") ||
                !info.getUrlPath().startsWith("/"))
            throw new Problem("Steam Cloud save changed or cannot be verified. Retry.");
        report.step=TRANSFER;
        Request.Builder request=new Request.Builder().url("https://"+info.getUrlHost()+info.getUrlPath());
        for(var header:info.getRequestHeaders()) request.addHeader(header.getName(),header.getValue());
        session.checkActive();
        try(Response response=http.newBuilder().followRedirects(false).build().newCall(request.build()).execute()) {
            report.response(response.code());
            if(response.code()!=200 || response.body()==null) throw new Problem("Steam Cloud download failed.");
            report.step=VERIFY;
            byte[] bytes=DsCloudSave.verify(response.body().byteStream(),info.getFileSize(),size,match.getShaFile());
            session.checkActive();
            Remote remote=new Remote();
            remote.path=path;
            remote.bytes=bytes;
            remote.change=list.getCurrentChangeNumber();
            remote.build=list.getAppBuildIDHwm();
            remote.platforms=match.getPlatformsToSync();
            return remote;
        }
    }

    static DsCloudSync sync(DsSteamSession session,OkHttpClient http,File root,int edition,
                            String baseline,long clientId,boolean syncNow)throws Exception {
        Remote before=read(session,http);
        session.report.step=EDITION;
        byte[] local=DsCloudSync.snapshot(root,edition);
        DsCloudSync plan=new DsCloudSync(local,before.bytes,edition,baseline,syncNow);
        DsCloudRecovery.retain(root,edition,DsCloudPull.scope(session.verifiedId,root,edition),local,before.bytes);
        if(plan.action!=DsCloudSync.Action.UPLOAD)return plan;

        SteamCloud cloud=session.client.getHandler(SteamCloud.class);
        byte[] data=plan.serial;
        byte[] sha=MessageDigest.getInstance("SHA-1").digest(data);
        session.report.step=UPLOAD;
        session.checkActive();
        var batch=session.await(cloud.beginAppUploadBatch(APP,"Isaac DS+",
                Collections.singletonList(before.path),Collections.emptyList(),clientId,before.build,session.scope));
        long id=batch.getBatchID();
        if(id==0)throw new Problem("Steam refused upload");
        boolean committed=false;
        try {
            var upload=session.await(cloud.beginFileUpload(APP,data.length,data.length,sha,
                    new java.util.Date(),before.path,before.platforms,session.client.getCellID(),
                    false,false,null,id,session.scope));
            if(upload.getEncryptFile() || upload.getBlockRequests().size()!=1)
                throw new Problem("Unsupported transfer");
            var block=upload.getBlockRequests().get(0);
            // EHTTPMethod PUT = 3. Accept only one complete, unencrypted HTTPS block.
            if(!block.getUseHttps() || block.getHttpMethod()!=3 || block.getBlockOffset()!=0 ||
                    block.getBlockLength()!=data.length || block.getExplicitBodyData().length!=0 ||
                    !block.getUrlHost().matches("[A-Za-z0-9.-]+(:443)?") || !block.getUrlPath().startsWith("/"))
                throw new Problem("Unsupported transfer");
            Request.Builder request=new Request.Builder().url("https://"+block.getUrlHost()+block.getUrlPath())
                    .put(RequestBody.create(data,null));
            for(var header:block.getRequestHeaders())request.addHeader(header.getName(),header.getValue());
            committed=plan.transfer(before,batch.getAppChangeNumber(),local,new DsCloudSync.Transfer(){
                public Remote read()throws Exception{
                    Remote result=DsSteamCloud.read(session,http);
                    session.report.step=CHANGED;
                    return result;
                }
                public byte[] local()throws Exception{return DsCloudSync.snapshot(root,edition);}
                public void put()throws Exception{
                    session.report.step=UPLOAD;
                    session.checkActive();
                    try(Response response=http.newBuilder().followRedirects(false).retryOnConnectionFailure(false)
                            .build().newCall(request.build()).execute()){
                        if(!response.isSuccessful())throw new Problem("Upload failed");
                    }
                    session.checkActive();
                }
                public boolean commit()throws Exception{
                    session.report.step=UPLOAD;
                    session.checkActive();
                    return session.await(cloud.commitFileUpload(true,APP,sha,before.path));
                }
            });
            if(!committed)throw new Problem("Steam declined save");
        } finally {
            if(session.client.isConnected())
                session.await(cloud.completeAppUploadBatch(APP,id,committed?EResult.OK:EResult.Fail));
        }
        Remote after=read(session,http);
        session.report.step=UPLOAD;
        before.verify(after,data);
        return plan;
    }
}
