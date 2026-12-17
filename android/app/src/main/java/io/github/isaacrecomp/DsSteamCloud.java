package io.github.isaacrecomp;

import in.dragonbra.javasteam.steam.handlers.steamcloud.AppFileChangeList;
import in.dragonbra.javasteam.steam.handlers.steamcloud.AppFileInfo;
import in.dragonbra.javasteam.steam.handlers.steamcloud.FileDownloadInfo;
import in.dragonbra.javasteam.steam.handlers.steamcloud.SteamCloud;
import java.util.Arrays;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import static io.github.isaacrecomp.DsSteamSession.APP;
import static io.github.isaacrecomp.DsCloudReport.Step.*;
import static io.github.isaacrecomp.DsGameInstall.Problem;

/** One authenticated read. No sync notifications, uploads, or persistent cache. */
final class DsSteamCloud {
    private DsSteamCloud() {}

    static byte[] download(DsSteamSession session, OkHttpClient http) throws Exception {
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
            return bytes;
        }
    }
}
