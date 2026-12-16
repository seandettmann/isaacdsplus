package io.github.isaacrecomp;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
final class DsMetadataTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    private static byte[] bytes(String s){return s.getBytes(StandardCharsets.US_ASCII);}
    public static void main(String[] args)throws Exception {
        String h="DSMETA1\t113200\n", row="Maggy\t0\tTWFnZ3k=\t\n";
        var result=DsMetadata.parse(bytes(h+row));check(result.size()==1&&result.get("Maggy").title.equals("Maggy"));
        String unicode=Base64.getEncoder().encodeToString("Café".getBytes(StandardCharsets.UTF_8));
        check(DsMetadata.parse(bytes(h+"Maggy\t1\t"+unicode+"\t\n")).get("Maggy").hidden);
        for(String bad:new String[]{h,h+row+row,h+row.replace("Maggy","unknown"),h+row.replace("\t0\t","\t2\t"),h+row.replace("TWFnZ3k=","/w=="),h+row.replace("TWFnZ3k=","Cg=="),h+row.stripTrailing(),h.replace("113200","250900")+row}){
            boolean rejected=false;try{DsMetadata.parse(bytes(bad));}catch(Exception e){rejected=true;}check(rejected);
        }
        System.out.println("PASS: Java metadata parser, UTF-8, hidden flag, malformed data and exact original IDs");
    }
}
