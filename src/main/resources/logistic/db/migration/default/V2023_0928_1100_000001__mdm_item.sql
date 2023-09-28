update mdm_item i set
	str_code = 'STANDARD_ROUTES'
from mdm_itemtype t
where t.id = i.itemtype_id
	and i.str_code is null
	and t.str_code = 'STANDARD_ROUTES'
;