package com.factory.andon.web;

import com.factory.andon.model.RepairDraft;
import com.factory.andon.model.RepairPhoto;
import com.factory.andon.model.RepairRecord;
import com.factory.andon.repo.DraftRepository;
import com.factory.andon.repo.PhotoRepository;
import com.factory.andon.repo.RepairRecordRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepairService {
    private final DraftRepository drafts;
    private final PhotoRepository photos;
    private final RepairRecordRepository records;
    private final PhotoStore store;

    public RepairService(DraftRepository drafts, PhotoRepository photos, RepairRecordRepository records,
                         PhotoStore store) {
        this.drafts = drafts;
        this.photos = photos;
        this.records = records;
        this.store = store;
    }

    @Transactional
    public boolean submit(String token, RepairRecord r) {
        RepairDraft d = drafts.lock(token).orElse(null);
        if (d == null) return false;
        List<RepairPhoto> list = photos.findByDraftTokenOrderById(token);
        if (!hasBoth(list)) return false;
        records.save(r);
        list.forEach(p -> p.attachTo(r.getId()));
        drafts.delete(d);
        return true;
    }

    public void deleteRecord(Long id) {
        List<RepairPhoto> list = photos.findByRecordIdOrderById(id);
        records.deleteById(id);
        list.forEach(p -> store.delete(p.getFileName()));
    }

    public void purge(LocalDateTime now) {
        for (RepairDraft d : drafts.findByStartTimeBefore(now.minusHours(48))) {
            for (RepairPhoto p : photos.findByDraftTokenOrderById(d.getToken())) {
                photos.delete(p);
                store.delete(p.getFileName());
            }
            drafts.delete(d);
        }
    }

    static List<RepairPhoto> ofPhase(List<RepairPhoto> list, String phase) {
        return list.stream().filter(p -> p.getPhase().equals(phase)).toList();
    }

    static boolean has(List<RepairPhoto> list, String phase) {
        return list.stream().anyMatch(p -> p.getPhase().equals(phase));
    }

    static boolean hasBoth(List<RepairPhoto> list) {
        return has(list, RepairPhoto.BEFORE) && has(list, RepairPhoto.AFTER);
    }
}
