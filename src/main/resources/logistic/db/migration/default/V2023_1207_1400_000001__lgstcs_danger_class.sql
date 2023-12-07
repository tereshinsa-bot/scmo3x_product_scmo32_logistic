ALTER TABLE public.lgstcs_danger_classes DROP CONSTRAINT IF EXISTS bk_lgstcs_danger_classes_dangerClass_idx;
alter table if exists lgstcs_danger_classes drop column if exists dangerclass cascade;
