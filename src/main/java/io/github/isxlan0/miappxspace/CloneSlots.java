package io.github.isxlan0.miappxspace;

import java.util.Properties;

/** Fixed identities; gaps never renumber another application's data. */
final class CloneSlots {
    static final int STOCK=999, MIN=900, CAPACITY=STOCK-MIN+1, DEFAULT_LIMIT=3;
    static final String LIMIT_KEY="config.max_clones";
    static int validateLimit(int limit){
        if(limit<1||limit>CAPACITY)throw new IllegalArgumentException("分身上限必须为 1–"+CAPACITY+"，不含原版应用。");
        return limit;
    }
    static int limit(Properties p){
        try{return validateLimit(Integer.parseInt(p.getProperty(LIMIT_KEY,Integer.toString(DEFAULT_LIMIT))));}
        catch(IllegalArgumentException invalid){return DEFAULT_LIMIT;}
    }
    static void setLimit(Properties p,int limit){p.setProperty(LIMIT_KEY,Integer.toString(validateLimit(limit)));}
    static int[] users(int limit){
        int[] result=new int[validateLimit(limit)];for(int i=0;i<result.length;i++)result[i]=STOCK-i;return result;
    }
    static boolean contains(int[] ids,int target){for(int id:ids)if(id==target)return true;return false;}
    static int count(int[] ids){int count=0;for(int id:ids)if(id!=0)count++;return count;}
    static boolean allowed(int id,int limit){return id<=STOCK&&id>STOCK-validateLimit(limit);}
    static int next(int[] ids,int limit){
        validateLimit(limit);
        if(count(ids)>=limit)throw new IllegalStateException("当前每个应用最多 "+limit+" 个分身（不含原版）；可调整全局上限，或先删除不需要的分身。");
        for(int id:users(limit))if(!contains(ids,id))return id;
        throw new IllegalStateException("没有可用的分身位置。");
    }
    static void requireCreate(int[] ids,int id,int limit){
        if(!allowed(id,limit))throw new IllegalArgumentException("目标不在当前启用的分身范围内；请先调整全局上限。");
        if(contains(ids,id))throw new IllegalStateException("这个分身已经存在。");
        int next=next(ids,limit);
        if(id!=next)throw new IllegalStateException("请先创建应用"+(1001-next)+"（空间 "+next+"）。");
    }
    static int quota(int limit,int[] owned){
        int result=validateLimit(limit);
        for(int id:owned)if(id>=MIN&&id<STOCK&&!allowed(id,limit))result++;
        return result;
    }
    static String label(CharSequence base,int id){return base.toString()+(id==0?"":Integer.toString(1001-id));}
    static String description(int id){return id==0?"主应用":id==STOCK?"系统分身":"分身 "+(1000-id);}
}
