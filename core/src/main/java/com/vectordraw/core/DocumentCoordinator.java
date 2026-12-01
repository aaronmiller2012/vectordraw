package com.vectordraw.core;

/** Immutable async-edit ticket; matching document identity alone is insufficient after undo. */
public final class DocumentCoordinator {
    private DocumentCoordinator(){}
    public static final class Ticket {
        public final Document base; public final int layer; public final long epoch;
        public Ticket(Document base,int layer,long epoch){if(base==null||layer<0||layer>=base.layers.size())throw new IllegalArgumentException("Invalid edit context");this.base=base;this.layer=layer;this.epoch=epoch;}
        public boolean valid(Document current,int active,long revision,boolean provisional){return !provisional&&current==base&&active==layer&&revision==epoch;}
    }
}
