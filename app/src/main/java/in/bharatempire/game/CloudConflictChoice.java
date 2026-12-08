package in.bharatempire.game;

import java.util.function.IntConsumer;

/** A one-shot handle for two provider snapshots. Nothing is selected by default. */
final class CloudConflictChoice {
    private final byte[][] candidates;
    private final IntConsumer onSelect;
    private final Runnable onCancel;
    private boolean handled;
    CloudConflictChoice(byte[] first,byte[] second,IntConsumer select,Runnable cancel){
        candidates=new byte[][]{first.clone(),second.clone()};
        onSelect=select;onCancel=cancel;
    }
    byte[] bytes(int index){return candidates[index].clone();}
    synchronized boolean select(int index){
        if(handled||index<0||index>=candidates.length)return false;
        handled=true;onSelect.accept(index);return true;
    }
    synchronized boolean cancel(){
        if(handled)return false;
        handled=true;onCancel.run();return true;
    }
}
