-- Первоначальное создание Пакетов для ДИ транспортировки
do $$
begin

  alter table sys_lastfieldkey
    add constraint tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx
    unique (table_name, field_name, subkey, prefix)
  ;

  declare
    cur cursor for
      select doc.id from lgstcs_leverage_document doc
      where doc.document_type = 'TR' and doc.bundle_id is null
      order by doc.id
      ;
    _code text;
    _docId bigint;
    _userId bigint;
    _bundleId bigint;
    _statusId bigint;

  begin

    _userId := (select id from adm_user u where u.login in ('admin','autotest') limit 1);
    _statusId := (select id from mdm_status where str_code = 'NEW' limit 1);

    open cur;
    loop
      fetch cur into _docId;
      exit when not found;

      --Генерация нового номера Пакета
      insert into sys_lastfieldkey
        (table_name, field_name, subkey, last_number, prefix, created_at, created_by, changed_at, changed_by)
      values
        ('lgstcs_bundle', 'str_code', '', 1, 'К_', now(), _userId, now(), _userId)
      on conflict on constraint tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx
      do
        update set
          last_number = sys_lastfieldkey.last_number + 1,
          version = sys_lastfieldkey.version + 1,
          changed_at = now(),
          changed_by = _userId
      ;
      _code := (select 'К_' || right('00000000'||cast(lk.last_number as varchar(10)), 8)
              from sys_lastfieldkey lk
              where lk.table_name = 'lgstcs_bundle'
                and lk.field_name = 'str_code'
                and lk.subkey = ''
                and lk.prefix = 'К_');

      -- Создание пакета
      insert into lgstcs_bundle
        (created_at, created_by, storm_single_string, str_code, version,
         contractor_notification, contractor_order_number, date_actual_end, date_actual_start, date_waybill, waybill,
         contract_id, contractor_id, contractorcontact_id, contractormandate_id, contractorsignatory_id,
         drivercontact_id, transportfleet_id, status_id)
      select
        now(), _userId, _code, _code, 0,
        contractor_notification, contractor_order_number, date_actual_end, date_actual_start, date_waybill, waybill,
        contract_id, contractor_id, contractorcontact_id, contractormandate_id, contractorsignatory_id,
        drivercontact_id, transportfleet_id, _statusId
      from lgstcs_leverage_document
      where id = _docId
      returning id into _bundleId
      ;

      -- Добавление в Пакет телефонов и email
      insert into lgstcs_bundle_contractor_email
        (document_id, email_id)
      select
        _bundleId, email_id
      from lgstcs_leverage_document_contractor_email
      where document_id = _docId
      ;
      insert into lgstcs_bundle_contractor_phone
        (document_id, phone_id)
      select
        _bundleId, phone_id
      from lgstcs_leverage_document_contractor_phone
      where document_id = _docId
      ;
      insert into lgstcs_bundle_driver_phone
        (document_id, phone_id)
      select
        _bundleId, phone_id
      from lgstcs_leverage_document_driver_phone
      where document_id = _docId
      ;

      -- Обновление ДИ
      update lgstcs_leverage_document set
        bundle_id = _bundleId,
        bundle_sequence = 1
      where id = _docId
      ;

    end loop;
    close cur;
  end;

  alter table sys_lastfieldkey
   drop constraint if exists tmp_bk_sys_lastfieldkey_table_name_field_name_subkey_prefix_idx
  ;

end
$$
