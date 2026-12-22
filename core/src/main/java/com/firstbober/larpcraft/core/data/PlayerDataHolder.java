package com.firstbober.larpcraft.core.data;

import java.util.Map;

/** Implemented on {@code PlayerEntity} by a core mixin; carries the per-player attachments. */
public interface PlayerDataHolder {
    /** Lazily created; keyed by attachment type. */
    Map<AttachmentType<?>, Object> larpcraft$attachments();
}
