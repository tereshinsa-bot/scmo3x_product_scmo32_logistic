--Заполнение пустых str_code в lgstcs_document_type
do $$
begin

if not exists (select 1 from lgstcs_document_type where str_code is null) then
  return;
end if;

alter table sys_lastfieldkey add constraint tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx unique (table_name, field_name, subkey, prefix)
;

declare
  cur cursor for
    select t.id from lgstcs_document_type t where t.str_code is null
  ;

  _tId bigint;

begin

  open cur;
  loop
    fetch cur into _tId;
    exit when not found;

  --Генерация нового номера
  insert into sys_lastfieldkey
    (table_name, field_name, subkey, last_number, prefix,
    created_at, created_by,
    changed_at, changed_by)
  values
    ('lgstcs_document_type', 'str_code', '', 1, '',
    now(), (select id from adm_user u where u.login in ('admin','autotest') limit 1),
    now(), (select id from adm_user u where u.login in ('admin','autotest') limit 1))
  on conflict on constraint tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx
  do
    update set
      last_number = sys_lastfieldkey.last_number + 1,
      version = sys_lastfieldkey.version + 1,
      changed_at = now(),
      changed_by = (select id from adm_user u where u.login in ('admin','autotest') limit 1)
  ;

  --Заполнение str_code
  update lgstcs_document_type set
    str_code = (select right('00000000'||cast(lk.last_number as varchar(10)), 8)
                from sys_lastfieldkey lk
                where lk.table_name = 'lgstcs_document_type'
                  and lk.field_name = 'str_code'
                  and lk.subkey = ''
                  and lk.prefix = '')
  where id = _tId
  ;

  end loop;
  close cur;
end;

alter table sys_lastfieldkey drop constraint if exists tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx
;

end
$$
