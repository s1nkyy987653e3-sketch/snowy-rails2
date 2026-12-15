package com.snowyrails.audio;

import java.util.LinkedHashMap;
import java.util.function.ToLongFunction;

/** Access-ordered cache bounded by retained payload as well as entry count. Not active playback memory. */
public final class WeightedMediaCache<K,V> {
    private record Entry<V>(V value,long bytes) {}
    private final LinkedHashMap<K,Entry<V>> entries=new LinkedHashMap<>(16,.75F,true);
    private final int maxEntries;
    private final long maxBytes;
    private final ToLongFunction<V> weigh;
    private long bytes;
    public WeightedMediaCache(int maxEntries,long maxBytes,ToLongFunction<V> weigh) {
        if(maxEntries<1||maxBytes<0)throw new IllegalArgumentException("Invalid cache bounds");
        this.maxEntries=maxEntries;this.maxBytes=maxBytes;this.weigh=weigh;
    }
    public synchronized V get(K key){var e=entries.get(key);return e==null?null:e.value();}
    public synchronized void put(K key,V value){
        long weight=weigh.applyAsLong(value);
        var previous=entries.remove(key);if(previous!=null)bytes-=previous.bytes();
        if(weight<0||weight>maxBytes)return;
        while(!entries.isEmpty()&&(entries.size()>=maxEntries||bytes>maxBytes-weight)){
            var iterator=entries.entrySet().iterator();var oldest=iterator.next();bytes-=oldest.getValue().bytes();iterator.remove();
        }
        entries.put(key,new Entry<>(value,weight));bytes+=weight;
    }
    public synchronized int size(){return entries.size();}
    public synchronized long bytes(){return bytes;}
    public synchronized void clear(){entries.clear();bytes=0;}
}
