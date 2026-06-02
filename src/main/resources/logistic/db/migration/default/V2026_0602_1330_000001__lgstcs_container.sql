do $$
begin
  if exists (select 1 from information_schema.tables where table_name = 'lgstcs_сontainer') then -- С русской с
    if exists (select 1 from information_schema.tables where table_name = 'lgstcs_container') then -- С английской c
        drop table lgstcs_container cascade;
    end if;
    alter table lgstcs_сontainer rename to lgstcs_container; -- Меняем русскую букву с на английскую c в названии таблицы
    if exists (select 1 from information_schema.columns where table_name = 'lgstcs_container' and column_name = 'сontainer_place_type') then
        alter table lgstcs_container rename column сontainer_place_type to container_place_type; -- Меняем русскую букву с на английскую c в названии поля
    end if;
    alter index if exists bk_lgstcs_сontainer_сontainer_place_type_idx rename to bk_lgstcs_container_container_place_type_idx; -- Меняем русскую букву с на английскую c в названии индекса
  end if;
end
$$
