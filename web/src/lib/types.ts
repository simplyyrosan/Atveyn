export interface PresetMetadata {
  title: string;
  description: string;
  institution: string;
  course: string;
  semester: string;
  tags: string[];
  createdAt?: string;
}

export type PresetClassType = "LECTURE" | "PRACTICAL" | "TUTORIAL" | "LAB";

export interface PresetSubject {
  key: string;
  name: string;
  code: string;
  colorHex: string;
}

export interface PresetScheduleEntry {
  subjectKey: string;
  dayOfWeek: number; // 1 = Mon ... 7 = Sun
  startTime: string; // HH:mm
  endTime: string;   // HH:mm
  room?: string;
  faculty?: string;
  classType: PresetClassType;
}

export interface TimetablePreset {
  schemaVersion: 1;
  type: "atveyn_timetable_preset";
  metadata: PresetMetadata;
  subjects: PresetSubject[];
  schedule: PresetScheduleEntry[];
}

export interface PresetRow {
  id: string;
  owner_id: string;
  schema_version: number;
  title: string;
  description: string;
  institution: string;
  course: string;
  semester: string;
  tags: string[];
  creator_name: string;
  download_count: number;
  report_count: number;
  status: "published" | "flagged" | "removed";
  created_at: string;
  updated_at: string;
  preset_subjects?: Array<{
    id?: string;
    subject_key: string;
    name: string;
    code: string;
    color_hex: string;
  }>;
  preset_schedule_entries?: Array<{
    id?: string;
    subject_key: string;
    day_of_week: number;
    start_time: string;
    end_time: string;
    room: string;
    faculty: string;
    class_type: PresetClassType;
  }>;
}
