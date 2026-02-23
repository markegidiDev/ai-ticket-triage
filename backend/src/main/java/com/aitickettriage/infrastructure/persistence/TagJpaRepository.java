package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.domain.Tag;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagJpaRepository extends JpaRepository<Tag, UUID> {

    List<Tag> findByNameIn(Collection<String> names);

    Optional<Tag> findByName(String name);
}
