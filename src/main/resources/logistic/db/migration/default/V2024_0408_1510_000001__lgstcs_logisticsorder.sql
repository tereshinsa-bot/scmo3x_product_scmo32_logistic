do $$
begin
  update lgstcs_logisticsorder lo set
    government_contract_id = coalesce(ct.government_contract_id, rct.government_contract_id)
  from mdm_contract ct
  left join contract_view v on v.id = ct.id
  left join mdm_contract rct on rct.id = v.root_contract_id
  where lo.government_contract_id is null
    and ct.id = lo.supplier_contract_id
  ;
end
$$
