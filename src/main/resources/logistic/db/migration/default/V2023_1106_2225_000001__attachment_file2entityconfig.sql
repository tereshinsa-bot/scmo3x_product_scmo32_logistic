do $$
begin
  update attachment_file2entityconfig set
    metaentityref_id = (select id from adm_entity where entity_name = 'LogisticsOrderInvoice')
  where metaentityref_id = (select id from adm_entity where entity_name = 'LogisticsOrderInvoices')
    and exists (select 1 from adm_entity where entity_name = 'LogisticsOrderInvoice')
    and not exists (select 1 from attachment_file2entityconfig where metaentityref_id = (select 1 from adm_entity where entity_name = 'LogisticsOrderInvoice'));
end
$$
