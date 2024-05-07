do $$
begin
  update mdm_item set
    itemplanninggroup_id = (select id from mdm_itemplanninggroup where str_code = 'SCMO_SYS_LOG_ITEMPLNGRP')
  where str_code = 'STANDARD_ROUTES'
    and itemplanninggroup_id is null
  ;
end
$$
