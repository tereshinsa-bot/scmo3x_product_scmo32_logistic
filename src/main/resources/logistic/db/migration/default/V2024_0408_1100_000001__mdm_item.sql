do $$
begin
  update mdm_item item set
    name = coalesce(st.name, '')||': '||
           coalesce(il.shipper_id::text, '')||' '||
           coalesce(il.shipper_address_id::text, '')||' - '||
           coalesce(il.receiver_id::text, '')||' '||
           coalesce(il.receiver_address_id::text, '')
  from mdm_item i
  join mdm_itemtype it on it.id = i.itemtype_id
  join mdm_itemlogistic il on il.item_id = i.id
  left join lgstcs_servicetype st on st.id = il.servicetype_id
  where i.id = item.id
    and it.str_code = 'LOGISTIC_LEVERAGE'
  ;
end
$$
