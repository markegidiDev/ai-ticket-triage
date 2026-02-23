package com.aitickettriage.application;

import com.aitickettriage.domain.Tag;
import java.util.Collection;
import java.util.List;

public interface TagRepositoryPort {

    List<Tag> findByNameIn(Collection<String> names);

    Tag save(Tag tag);
}
