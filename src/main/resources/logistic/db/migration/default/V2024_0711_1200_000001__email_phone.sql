do $$
begin
 --Логистическая заявка
  insert into lgstcs_logisticsorder_shipper_phone
    (logisticsorder_id, phone_id)
  select
    lo.id, t.id
  from lgstcs_logisticsorder lo
  join mdm_contractor_contact_phone t on t.contractorcontact_id = lo.shippercontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_logisticsorder_shipper_phone jn where jn.logisticsorder_id = lo.id)
  ;
  insert into lgstcs_logisticsorder_shipper_email
    (logisticsorder_id, email_id)
  select
    lo.id, t.id
  from lgstcs_logisticsorder lo
  join mdm_contractor_contact_email t on t.contractorcontact_id = lo.shippercontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_logisticsorder_shipper_email jn where jn.logisticsorder_id = lo.id)
  ;

  insert into lgstcs_logisticsorder_receiver_phone
    (logisticsorder_id, phone_id)
  select
    lo.id, t.id
  from lgstcs_logisticsorder lo
  join mdm_contractor_contact_phone t on t.contractorcontact_id = lo.receivercontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_logisticsorder_receiver_phone jn where jn.logisticsorder_id = lo.id)
  ;
  insert into lgstcs_logisticsorder_receiver_email
    (logisticsorder_id, email_id)
  select
    lo.id, t.id
  from lgstcs_logisticsorder lo
  join mdm_contractor_contact_email t on t.contractorcontact_id = lo.receivercontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_logisticsorder_receiver_email jn where jn.logisticsorder_id = lo.id)
  ;

  --Документ исполнения
  insert into lgstcs_leverage_document_contractor_phone
    (document_id, phone_id)
  select
    doc.id, t.id
  from lgstcs_leverage_document doc
  join mdm_contractor_contact_phone t on t.contractorcontact_id = doc.contractorcontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_leverage_document_contractor_phone jn where jn.document_id = doc.id)
  ;
  insert into lgstcs_leverage_document_contractor_email
    (document_id, email_id)
  select
    doc.id, t.id
  from lgstcs_leverage_document doc
  join mdm_contractor_contact_email t on t.contractorcontact_id = doc.contractorcontact_id and t.obsoleted = false
  where not exists (select 1 from lgstcs_leverage_document_contractor_email jn where jn.document_id = doc.id)
  ;

  --Логистическое плечо
  insert into jm_jobcomponentlogistic_contractor_phone
    (jobcomponentlogistic_id, phone_id)
  select
    jcl.id, t.id
  from jm_jobcomponentlogistic jcl
  join mdm_contractor_contact_phone t on t.contractorcontact_id = jcl.contractorcontact_id and t.obsoleted = false
  where not exists (select 1 from jm_jobcomponentlogistic_contractor_phone jn where jn.jobcomponentlogistic_id = jcl.id)
  ;
  insert into jm_jobcomponentlogistic_contractor_email
    (jobcomponentlogistic_id, email_id)
  select
    jcl.id, t.id
  from jm_jobcomponentlogistic jcl
  join mdm_contractor_contact_email t on t.contractorcontact_id = jcl.contractorcontact_id and t.obsoleted = false
  where not exists (select 1 from jm_jobcomponentlogistic_contractor_email jn where jn.jobcomponentlogistic_id = jcl.id)
  ;
end
$$
