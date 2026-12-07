package in.bharatempire.game;

/** A deletion is scoped to the exact signed-in player and game snapshot inspected before consent. */
final class CloudBackupTarget {
    static final String SLOT="gully_tycoon_save";
    final String playerId;
    final String snapshotId;
    final long modifiedAt;

    private CloudBackupTarget(String playerId,String snapshotId,long modifiedAt){
        this.playerId=playerId;this.snapshotId=snapshotId;this.modifiedAt=modifiedAt;
    }
    static CloudBackupTarget reviewed(String playerId,String slot,String snapshotId,long modifiedAt){
        if(playerId==null||playerId.isEmpty()||snapshotId==null||snapshotId.isEmpty()
                ||!SLOT.equals(slot)||modifiedAt<=0)return null;
        return new CloudBackupTarget(playerId,snapshotId,modifiedAt);
    }
    boolean sameVersion(CloudBackupTarget latest){
        return latest!=null&&playerId.equals(latest.playerId)&&snapshotId.equals(latest.snapshotId)
                &&modifiedAt==latest.modifiedAt;
    }
    boolean receiptMatches(String deletedId){return snapshotId.equals(deletedId);}
}
