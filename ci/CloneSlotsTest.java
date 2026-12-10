package io.github.isxlan0.miappxspace;

import java.util.Arrays;
import java.util.Properties;

/** Host-only policy tests: no Android APIs, device or root required. */
public final class CloneSlotsTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void rejects(Runnable action){
        try{action.run();throw new AssertionError("Expected rejection");}
        catch(IllegalArgumentException|IllegalStateException expected){checks++;}
    }
    public static void main(String[] args){
        Properties settings=new Properties();
        check(CloneSlots.limit(settings)==3,"upgrade keeps original default");
        for(String bad:new String[]{"0","101","-1","NaN","2147483648"}){
            settings.setProperty(CloneSlots.LIMIT_KEY,bad);
            check(CloneSlots.limit(settings)==3,"corrupt stored limit fails closed: "+bad);
        }
        settings.setProperty("space.990","123");settings.setProperty("app.990.example.app","123");
        CloneSlots.setLimit(settings,10);
        check(CloneSlots.limit(settings)==10,"custom limit persists in registry");
        CloneSlots.setLimit(settings,1);
        check("123".equals(settings.getProperty("space.990"))&&"123".equals(settings.getProperty("app.990.example.app")),"lowering never deletes profiles or apps");
        for(int invalid:new int[]{0,-1,101,Integer.MAX_VALUE})rejects(()->CloneSlots.setLimit(settings,invalid));
        for(int limit=1;limit<=100;limit++){
            final int cap=limit;
            int[] users=CloneSlots.users(cap);
            check(users.length==cap&&users[0]==999&&users[cap-1]==1000-cap,"bounded descending fixed identities");
            int[] installed=new int[cap+1];installed[0]=0;
            for(int i=0;i<cap;i++){
                int[] before=Arrays.copyOf(installed,i+1);
                check(CloneSlots.next(before,cap)==999-i,"all enabled slots allocatable");
                CloneSlots.requireCreate(before,999-i,cap);installed[i+1]=999-i;
            }
            rejects(()->CloneSlots.next(installed,cap));
            check(!CloneSlots.allowed(1000,cap)&&!CloneSlots.allowed(899,cap)&&!CloneSlots.allowed(0,cap),"non-clone users rejected");
        }
        check(CloneSlots.next(new int[]{0,999,997},5)==998,"fill a gap without renumbering another clone");
        rejects(()->CloneSlots.requireCreate(new int[]{0},998,5));
        rejects(()->CloneSlots.requireCreate(new int[]{0,999},999,5));
        rejects(()->CloneSlots.requireCreate(new int[]{0,999},996,3));
        rejects(()->CloneSlots.next(new int[]{0,999,998,990},2));
        check(CloneSlots.quota(3,new int[]{998,997,990,900})==5,"retain owned profiles outside configured range in system quota");
        check(CloneSlots.quota(10,new int[]{998,997,990})==10,"do not double count expanded slots");
        check(CloneSlots.quota(100,new int[]{998,900})==100,"capacity boundary");
        check(CloneSlots.label("App",991).equals("App10")&&CloneSlots.label("App",900).equals("App101"),"multi-digit labels");
        System.out.println("PASS: "+checks+" clone policy checks (limits 1..100, holes, lowering, quotas, stable IDs)");
    }
}
