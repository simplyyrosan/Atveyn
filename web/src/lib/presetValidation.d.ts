import type { TimetablePreset } from "./types";

export const MAX_PRESET_BYTES: number;
export const PRESET_TYPE_IDENTIFIER: string;
export const CURRENT_SCHEMA_VERSION: number;

export function sanitizeText(value: unknown, maxLen?: number): string;
export function scanForbiddenKeys(node: unknown, path?: string, hits?: string[]): string[];
export function validatePresetJsonString(rawJson: string): {
  valid: boolean;
  errors: string[];
  preset: TimetablePreset | null;
};
export function validatePresetObject(parsed: unknown): {
  valid: boolean;
  errors: string[];
  preset: TimetablePreset | null;
};
