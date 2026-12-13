package me.retrodaredevil.solarthing.annotations;

import org.jspecify.annotations.NullMarked;

/**
 * A marker annotation to make it easy to find things that are specific to CouchDB.
 * Classes annotated with this may be planned for removal or repurposing once PostgreSQL support becomes good.
 * https://github.com/wildmountainfarms/solarthing/issues/231
 */
@NullMarked
public @interface IsCouchDbSpecific {
}
