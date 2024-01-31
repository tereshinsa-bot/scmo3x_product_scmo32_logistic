update lgstcs_order_type set
  str_code = 'URGENT'
where str_code = 'UNPLANNED';
update lgstcs_order_type set
  number = 1
where str_code = 'PLANNED';
update lgstcs_order_type set
  number = 2
where str_code = 'EMERGENCY';
update lgstcs_order_type set
  number = 3
where str_code = 'URGENT';