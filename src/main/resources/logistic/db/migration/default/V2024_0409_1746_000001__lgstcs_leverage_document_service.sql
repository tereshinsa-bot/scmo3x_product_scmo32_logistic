do $$
begin
  update lgstcs_leverage_document_service ds set
    cost = s2c.cost
  from mdm_service2contract s2c
  where s2c.id = ds.service2contract_id
    and ds.cost is null
  ;
end
$$
