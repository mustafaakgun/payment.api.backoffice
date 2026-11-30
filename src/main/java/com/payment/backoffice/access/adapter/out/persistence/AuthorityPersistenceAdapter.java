package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.backoffice.access.application.port.out.AuthorityStore;
import com.payment.backoffice.access.domain.Authority;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class AuthorityPersistenceAdapter implements AuthorityStore {

    private final AuthorityRepository authorities;
    private final UserAuthorityRepository userAuthorities;

    AuthorityPersistenceAdapter(AuthorityRepository authorities, UserAuthorityRepository userAuthorities) {
        this.authorities = authorities;
        this.userAuthorities = userAuthorities;
    }

    @Override
    public List<Authority> findAll() {
        return authorities.findAll(Sort.by("code")).stream().map(AuthorityPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<Authority> findByCode(String code) {
        return authorities.findByCode(code).map(AuthorityPersistenceAdapter::toDomain);
    }

    /** Grant rows that stay the same are kept, so the change history shows only what changed. */
    @Override
    public Authority save(Authority authority) {
        AuthorityEntity entity;
        if (authority.id() == null) {
            entity = new AuthorityEntity();
            entity.setCode(authority.code());
        } else {
            entity = authorities.findById(authority.id()).orElseThrow(() -> new ResourceNotFoundException("Authority", authority.code()));
            if (!Objects.equals(entity.getVersion(), authority.version())) {
                throw new ConflictException("access.version.stale", "the authority was changed in the meantime");
            }
        }
        entity.setName(authority.name());
        entity.setDescription(authority.description());
        entity.setEnabled(authority.enabled());

        Set<String> menus = authority.menus();
        entity.getMenus().removeIf(s -> !menus.contains(s.getMenuKey()));
        Set<String> presentMenus = entity.getMenus().stream().map(AuthorityMenuEntity::getMenuKey)
                .collect(Collectors.toSet());
        menus.stream().filter(key -> !presentMenus.contains(key))
                .forEach(key -> entity.getMenus().add(new AuthorityMenuEntity(entity, key)));

        return toDomain(authorities.saveAndFlush(entity));
    }

    @Override
    public Map<String, Long> holderCounts() {
        Map<String, Long> counts = new HashMap<>();
        userAuthorities.countPerAuthority().forEach(row -> counts.put((String) row[0], (Long) row[1]));
        return counts;
    }

    private static Authority toDomain(AuthorityEntity e) {
        Set<String> menus = e.getMenus().stream().map(AuthorityMenuEntity::getMenuKey)
                .collect(Collectors.toSet());

        return Authority.restore(e.getId(), e.getCode(), e.getName(), e.getDescription(),
                Boolean.TRUE.equals(e.getEnabled()), menus, e.getVersion());
    }
}
