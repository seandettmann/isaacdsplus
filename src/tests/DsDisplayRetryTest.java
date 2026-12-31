package io.github.isaacrecomp;

public class DsDisplayRetryTest {
    private static void expect(DsDisplayRetry retry,int ms){
        if(retry.nextDelayMs()!=ms)throw new AssertionError("Expected delay "+ms);
    }
    public static void main(String[] args){
        DsDisplayRetry retry=new DsDisplayRetry();
        expect(retry,0);
        for(int cycle=0;cycle<1000;cycle++){
            retry.start();
            expect(retry,250);
            expect(retry,500);
            expect(retry,1000);
            expect(retry,0);
            expect(retry,0);
            retry.attached();
            expect(retry,250);
            expect(retry,500);
            retry.drawn();
            expect(retry,250);
            retry.stop();
            retry.attached();
            retry.drawn();
            expect(retry,0);
        }
        System.out.println("PASS: 1,000 display retry cycles, exhaustion, draw recovery and stop");
    }
}
