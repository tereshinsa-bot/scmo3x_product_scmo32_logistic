do $$
begin 

	-- Заполнение нового поля ПРИОРИТЕТ (PRIORITY) в таблице ВИДЫ ЛОГИСТИЧЕСКОЙ ЗАЯВКИ (LGSTCS_ORDER_TYPE)

	update lgstcs_order_type set
		priority = 1
	where str_code = 'URGENT'
	;

	update lgstcs_order_type set
		priority = 2
	where str_code = 'EMERGENCY'
	;

	update lgstcs_order_type set
		priority = 3
	where str_code = 'PLANNED'
	;

end
$$
