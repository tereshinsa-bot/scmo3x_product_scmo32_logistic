do $$
begin
	delete from mdm_statustransition
	where entity_name = 'TRANSPORTATIONDOCUMENT'
	  and status_from_id is null and status_to_id in (select id from mdm_status where str_code = 'UNREADY')
	;
end
$$
