package com.snowyrails.train.vs;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Tracks live registry identity, not just a dimension name reused by another server. */
public final class ListenerBindings {
    private record Binding(Map<Integer,Object> registry, int id, Object listener) {
        void detach() { registry.remove(id, listener); }
    }
    private final Map<String,Binding> bindings = new HashMap<>();
    public synchronized boolean ensure(String dimension, Map<Integer,Object> registry, int id, Supplier<Object> factory) {
        Binding old=bindings.get(dimension);
        if(old!=null&&old.registry()==registry&&registry.get(id)==old.listener())return false;
        // Do not mark an attempt successful if construction/installation fails.
        Object listener=java.util.Objects.requireNonNull(factory.get());
        registry.put(id,listener);
        if(old!=null&&old.registry()!=registry)old.detach();
        bindings.put(dimension,new Binding(registry,id,listener));
        return true;
    }
    public synchronized boolean isCurrent(String dimension, Map<Integer,Object> registry, int id, Object listener) {
        Binding current=bindings.get(dimension);
        return current!=null&&current.registry()==registry&&current.id()==id
                &&current.listener()==listener&&registry.get(id)==listener;
    }
    public synchronized boolean hasCurrent(String dimension){
        Binding current=bindings.get(dimension);
        return current!=null&&current.registry().get(current.id())==current.listener();
    }
    public synchronized void release(String dimension) {
        Binding old=bindings.remove(dimension);if(old!=null)old.detach();
    }
    public synchronized void clear() {
        for(var binding:bindings.values())binding.detach();
        bindings.clear();
    }
}
