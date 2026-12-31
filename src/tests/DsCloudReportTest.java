package io.github.isaacrecomp;

import static io.github.isaacrecomp.DsCloudReport.Step.*;
import static io.github.isaacrecomp.DsRestoreTest.check;

public class DsCloudReportTest {
    public static void main(String[] args){
        DsCloudReport r=new DsCloudReport();
        check(r.describe(true).contains("Timed out"));
        r.listed(0,true);
        check(r.step==PARTIAL);
        r.listed(0,false);
        r.missing();
        check(r.step==EMPTY);
        r.listed(3,false);
        r.missing();
        check(r.step==INACTIVE);
        String sensitive="private-account-12345";
        check(r.candidate("https://"+sensitive+"/","notserial.txt")==null);
        r.missing();
        check(r.step==NAME);
        check(r.candidate("",sensitive+"/serial.txt")==null);
        r.missing();
        check(r.step==LOCATION && r.describe(false).contains("3 listed, 2 active"));
        check("%GameInstall%serial.txt".equals(r.candidate("","%GameInstall%serial.txt")));
        check(r.ambiguous() && r.step==LOCATION);
        for(DsCloudReport.Step step:DsCloudReport.Step.values()){
            r.step=step;
            for(boolean timeout:new boolean[]{true,false}){
                String summary=r.describe(timeout);
                check(!summary.contains(sensitive) && !summary.contains("https") && !summary.contains("GameInstall"));
                check(summary.length()<140);
            }
        }
        r.step=TRANSFER;
        r.response(200);
        check(!r.describe(false).contains("HTTP"));
        r.response(403);
        check(r.describe(false).contains("HTTP 403"));
        System.out.println("PASS: Cloud listing categories, count-only summaries, timeout, HTTP status and privacy");
    }
}
