update lgstcs_order_type set
  str_code = case name
               when 'Аварийная' then 'EMERGENCY'
               when 'Плановая' then 'PLANNED'
               when 'Внеплановая' then 'UNPLANNED'
             end
where str_code is null or str_code = ''
;
