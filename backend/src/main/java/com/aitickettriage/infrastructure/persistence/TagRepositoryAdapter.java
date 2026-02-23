package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.TagRepositoryPort;
import com.aitickettriage.domain.Tag;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class TagRepositoryAdapter implements TagRepositoryPort {

    private final TagJpaRepository tagJpaRepository;

    public TagRepositoryAdapter(TagJpaRepository tagJpaRepository) {
        this.tagJpaRepository = tagJpaRepository;
    }

    @Override
    public List<Tag> findByNameIn(Collection<String> names) {
        return tagJpaRepository.findByNameIn(names);
    }

    @Override
    public Tag save(Tag tag) {
        return tagJpaRepository.save(tag);
    }
}
