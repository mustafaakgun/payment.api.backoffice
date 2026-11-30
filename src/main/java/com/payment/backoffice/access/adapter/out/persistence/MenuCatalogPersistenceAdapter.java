package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.backoffice.access.application.port.out.MenuCatalogStore;
import com.payment.backoffice.access.domain.MenuCatalog;
import com.payment.backoffice.access.domain.Menu;
import com.payment.backoffice.access.domain.MenuKind;
import org.springframework.stereotype.Component;

@Component
class MenuCatalogPersistenceAdapter implements MenuCatalogStore {

    private final MenuRepository menus;
    MenuCatalogPersistenceAdapter(MenuRepository menus) {
        this.menus = menus;
    }

    @Override
    public MenuCatalog load() {
        return new MenuCatalog(menus.findAll().stream().map(MenuCatalogPersistenceAdapter::menu).toList());
    }

    private static Menu menu(MenuEntity e) {
        return new Menu(e.getMenuKey(), e.getParentKey(), MenuKind.valueOf(e.getKind()), e.getTitleKey(),
                e.getRoute(), e.getIcon(), e.getSortOrder(), Boolean.TRUE.equals(e.getManagement()));
    }

}
