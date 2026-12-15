import type { Lesson } from '../lesson/types';

// All lesson content lives in JSON files next to this module. Never hardcode lessons in components.
const modules = import.meta.glob<Lesson>('./*/*.json', { eager: true, import: 'default' });

export const allLessons: Lesson[] = Object.values(modules).sort((a, b) => a.id.localeCompare(b.id));
