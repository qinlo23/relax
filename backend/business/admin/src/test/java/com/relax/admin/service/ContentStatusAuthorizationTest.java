package com.relax.admin.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.relax.admin.convert.*;
import com.relax.admin.domain.dto.*;
import com.relax.admin.domain.entity.*;
import com.relax.admin.mapper.*;
import com.relax.admin.service.impl.*;
import com.relax.common.oss.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class ContentStatusAuthorizationTest {
    @Test
    void videoEditorCannotChangeStatusThroughGeneralUpdate() {
        var mapper = mock(HeroVideoMapper.class);
        var convert = mock(HeroVideoConvert.class);
        var storage = mock(FileStorageService.class);
        var service = new HeroVideoServiceImpl(mapper, convert, storage);
        var existing = new HeroVideoDO();
        existing.setId(1L);
        existing.setStatus(1);
        when(mapper.selectById(1L)).thenReturn(existing);
        var dto = new HeroVideoDTO();
        dto.setId(1L);
        dto.setStatus(0);
        assertThrows(AccessDeniedException.class, () -> service.update(dto));
        verifyNoInteractions(storage);
        dto.setStatus(1);
        var update = new HeroVideoDO();
        update.setStatus(1);
        when(convert.DTOConvertDO(dto)).thenReturn(update);
        assertTrue(service.update(dto));
        verify(mapper).updateById(argThat((HeroVideoDO row) -> row.getStatus() == null));
    }

    @Test
    void menuEditorCannotChangeStatusThroughGeneralUpdate() {
        var mapper = mock(MenuItemMapper.class);
        var convert = mock(MenuItemConvert.class);
        var storage = mock(FileStorageService.class);
        var service = new MenuItemServiceImpl(mapper, convert, storage);
        var existing = new MenuItemDO();
        existing.setId(1L);
        existing.setStatus(1);
        when(mapper.selectById(1L)).thenReturn(existing);
        var dto = new MenuItemDTO();
        dto.setId(1L);
        dto.setStatus(0);
        assertThrows(AccessDeniedException.class, () -> service.update(dto));
        verifyNoInteractions(storage);
        dto.setStatus(1);
        var update = new MenuItemDO();
        update.setStatus(1);
        when(convert.DTOConvertDO(dto)).thenReturn(update);
        assertTrue(service.update(dto));
        verify(mapper).updateById(argThat((MenuItemDO row) -> row.getStatus() == null));
    }
}
