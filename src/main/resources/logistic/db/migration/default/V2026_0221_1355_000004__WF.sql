/*
*	FEAT #21283 Заполнение признака "Рабочий процесс" в MetaEntity. Рефактор наследования РП.
*/

do $$
begin
	if exists(select 1 from information_schema.columns where table_name = 'adm_entity' and column_name = 'workflow_avail')
	then
		-- LOGISTIC
		update adm_entity set workflow_avail = true
		where entity_name = 'LogisticsOrder';

		if exists(select 1 from information_schema.tables where table_name = 'lgstcs_logisticsorder_workflow') then
			update bpm_workflow_base set me_id = ae.id
			from lgstcs_logisticsorder_workflow w cross join adm_entity ae
			where bpm_workflow_base.id = w.id and ae.entity_name = 'LogisticsOrder';

			drop table public.lgstcs_logisticsorder_workflow;
		end if;

		update adm_entity set workflow_avail = true
		where entity_name = 'MultipurposeHaulDocument';

		if exists(select 1 from information_schema.tables where table_name = 'lgstcs_multipurposehaul_document_workflow') then
			update bpm_workflow_base set me_id = ae.id
			from lgstcs_multipurposehaul_document_workflow w cross join adm_entity ae
			where bpm_workflow_base.id = w.id and ae.entity_name = 'MultipurposeHaulDocument';

			drop table public.lgstcs_multipurposehaul_document_workflow;
		end if;

		update adm_entity set workflow_avail = true
		where entity_name = 'ShipmentDocument';

		if exists(select 1 from information_schema.tables where table_name = 'lgstcs_shipment_document_workflow') then
			update bpm_workflow_base set me_id = ae.id
			from lgstcs_shipment_document_workflow w cross join adm_entity ae
			where bpm_workflow_base.id = w.id and ae.entity_name = 'ShipmentDocument';

			drop table public.lgstcs_shipment_document_workflow;
		end if;

		update adm_entity set workflow_avail = true
		where entity_name = 'StoringDocument';

		if exists(select 1 from information_schema.tables where table_name = 'lgstcs_storing_document_workflow') then
			update bpm_workflow_base set me_id = ae.id
			from lgstcs_storing_document_workflow w cross join adm_entity ae
			where bpm_workflow_base.id = w.id and ae.entity_name = 'StoringDocument';

			drop table public.lgstcs_storing_document_workflow;
		end if;

		update adm_entity set workflow_avail = true
		where entity_name = 'TransportationDocument';

		if exists(select 1 from information_schema.tables where table_name = 'lgstcs_transportation_document_workflow') then
			update bpm_workflow_base set me_id = ae.id
			from lgstcs_transportation_document_workflow w cross join adm_entity ae
			where bpm_workflow_base.id = w.id and ae.entity_name = 'TransportationDocument';

			drop table public.lgstcs_transportation_document_workflow;
		end if;

	end if;
end
$$