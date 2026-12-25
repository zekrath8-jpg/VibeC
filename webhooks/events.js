/**
 * Key VibeComics app events that are delivered to customer endpoints through Svix.
 * Names follow Svix's `<group>.<event>` convention.
 */
export const EVENTS = {
  COMIC_ADDED_TO_LIBRARY: "comic.added_to_library",
  COMIC_READING_STARTED: "comic.reading_started",
  COMIC_PROGRESS_UPDATED: "comic.progress_updated",
  COMIC_COMPLETED: "comic.completed",
  COMIC_FAVORITED: "comic.favorited",
  STATS_GOAL_REACHED: "stats.goal_reached",
};

export const EVENT_TYPES = Object.freeze(Object.values(EVENTS));
