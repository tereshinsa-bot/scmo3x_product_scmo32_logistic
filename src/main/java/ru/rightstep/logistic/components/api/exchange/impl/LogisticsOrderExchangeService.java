package ru.rightstep.logistic.components.api.exchange.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.IJobLeverageExchangeService;
import ru.rightstep.logistic.components.api.exchange.ILogisticsOrderInvoiceExchangeService;
import ru.rightstep.logistic.components.api.exchange.ILogisticsOrderPackagesExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.JobLeverageModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderInvoiceModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderPackagesModel;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import java.beans.PropertyDescriptor;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Сервис загрузки "Логистическая заявка" */
@Service(LogisticsOrderRoot.NAME)
public class LogisticsOrderExchangeService extends AbstractObjectExchangeService<LogisticsOrderRoot, LogisticsOrderModel> {

	@Autowired
	private ILogisticsOrderInvoiceExchangeService logisticsOrderInvoiceExchangeService;

	@Autowired
	private ILogisticsOrderPackagesExchangeService logisticsOrderPackagesExchangeService;

	@Autowired
	private IJobLeverageExchangeService jobLeverageExchangeService;

	@Override
	protected Long createElement(LogisticsOrderModel element, int index, Long appId, Long userId) throws Exception {
		User usr = StormEntity.findByIDRO(User.class, userId);
		Locale locale = Locale.getDefault();

		LogisticsOrder m = new LogisticsOrder();
		m.initRecord(null, usr, locale);
		m.str_code = element.getCode();
		m.supplier_id = element.getSupplier_id();
		m.incoterm_id = element.getIncoterm_id();
		m.receiver_id = element.getReceiver_id();
		m.receiver_address_id = element.getReceiverAddress_id();
		m.receiver_contact_id = element.getReceiverContact_id();
		m.receiver_email_ids = ScmoTools.IdsToString(element.getReceiverEmails_ids());
		m.receiver_phone_ids = ScmoTools.IdsToString(element.getReceiverPhones_ids());
		m.shipment_name = element.getShipmentName();
		m.goods_owner_id = element.getGoodsOwner_id();
		m.shipper_address_id = element.getShipperAddress_id();
		m.shipper_contact_id = element.getShipperContact_id();
		m.shipper_email_ids = ScmoTools.IdsToString(element.getShipperEmails_ids());
		m.shipper_phone_ids = ScmoTools.IdsToString(element.getShipperPhones_ids());
		m.date_ready_to_ship = element.getDateReadyToShip();
		m.requested_date = element.getRequestedDate();
		m.funding_source_id = element.getFundingSource_id();
		m.costcenter_id = element.getCostcenter_id();
		m.analytical_object_id = element.getAnalytical_object_id();
		m.cashflowbidgetitem_id = element.getCashflowbidgetitem_id();
		m.delivery_objective_id = element.getDeliveryObjective_id();
		m.projectClassification_id = element.getProjectClassification_id();
		if (element.getCostReclaim() != null) {m.cost_reclaim = element.getCostReclaim();}
		m.hazard_class_id = element.getHazardClass_id();
		if (element.getHazardous() != null) {m.hazardous = element.getHazardous();}
		m.customer_contact_id = element.getCustomerContact_id();
		m.supplier_contract_id = element.getSupplierContract_id();
		m.planner_mlmnode_id = element.getPlanner_mlmnode_id();
		m.planner_email = element.getPlanner_email();
		m.planner_phone = element.getPlanner_phone();
		m.planner_contact_id = element.getPlanner_contact_id();
		m.programClassification_id = element.getProgramClassification_id();
		m.shipper_id = element.getShipper_id();
		if (element.getLogisticsOrderType_id() != null) {m.logisticsorder_type_id = element.getLogisticsOrderType_id();}
		m.insurance_id = element.getInsurance_id();
		m.economist_id = element.getEconomist_id();
		m.leader_id = element.getLeader_id();
		m.item_id = element.getItem_id();
		m.date_receive = element.getDate_receive();
		m.date_due = element.getDate_due();
		m.completion_rate = element.getCompletion_rate();
		m.status_id = element.getStatus_id();
		if (element.getCustoms() != null) {m.customs = element.getCustoms();}
		if (element.getStoring() != null) {m.storing = element.getStoring();}
		if (element.getShipment_RF() != null) {m.shipment_RF = element.getShipment_RF();}
		if (element.getShipment_abroad() != null) {m.shipment_abroad = element.getShipment_abroad();}
		if (element.getIsChanged() != null) {m.is_changed = element.getIsChanged();}
		m.deliveryBySupplier = element.getDeliveryBySupplier();
		m.shipmentBySupplier = element.getShipmentBySupplier();
		m.shippingArea_id = element.getShippingArea_id();
		m.deliveryArea_id = element.getDeliveryArea_id();
		m.customer_mlmnode_id = element.getCustomer_mlmnode_id();
		m.customer_email = element.getCustomer_email();
		m.customer_phone = element.getCustomer_phone();
		if (element.getFragile() != null) {m.fragile = element.getFragile();}
		if (element.getProneToBroke() != null) {m.prone_to_broke = element.getProneToBroke();}
		if (element.getDoNotTilt() != null) {m.do_not_tilt = element.getDoNotTilt();}
		if (element.getStackingControl() != null) {m.stacking_control = element.getStackingControl();}
		if (element.getNumberStackingTiers() != null) {m.number_stacking_tiers = element.getNumberStackingTiers();}
		if (element.getTemperatureControl() != null) {m.temperature_control = element.getTemperatureControl();}
		m.temperature_min = element.getTemperatureMin();
		m.temperature_max = element.getTemperatureMax();
		m.shipment_name_eng = element.getShipmentNameEng();
		m.cost_of_goods = element.getCost_of_goods();
		m.currency_id = element.getCurrency_id();
		m.voucherlineTotalServicesAmount = element.getVoucherlineTotalServicesAmount();
		m.note = element.getNote();
		m.leader_mlmnode_id = element.getLeader_mlmnode_id();
		m.leader = element.getLeader_sss();
		m.leader_email = element.getLeader_email();
		m.leader_phone = element.getLeader_phone();
		m.economist_mlmnode_id = element.getEconomist_mlmnode_id();
		m.economist_personRole_id = element.getEconomist_personRole_id();
		m.economist_email = element.getEconomist_email();
		m.economist_phone = element.getEconomist_phone();
		m.date_actual_start = element.getDate_actual_start();
		m.date_actual_end = element.getView_dateActualEnd();
		m.totalServicesAmount = element.getTotalServicesAmount();

		// UDF
		setUDFVals(element, m);

		StormResult res = m.save(usr, true, false, null);
		if(!res.wasSuccessful()){
			throw new ApplicationException(res.getLastMessage());
		}

		if (element.getInvoices()!=null){
			for (LogisticsOrderInvoiceModel loim:element.getInvoices()){
				if (loim.getId() != null) {
					LogisticsOrderInvoice mef = StormEntity.findByID(LogisticsOrderInvoice.class, loim.getId());
					if (mef != null && !mef.logisticsorder_id.equals(m.getId())) {
						throw new ApplicationException(String.format("Невозможно привязать к новому заказу {id=%d} строку заказа от другого заказу {id=%d}", m.getId(), mef.logisticsorder_id));
					}
					if (mef != null) {
						logisticsOrderInvoiceExchangeService.updateElement(loim, loim.getId(), appId, userId);
						continue;
					}
				}
				loim.setLogisticsOrder_id(m.getId());
				Long loi_id = logisticsOrderInvoiceExchangeService.createElement(loim, 0, appId, userId);
				if (loi_id != null && loi_id > 0)
					exchangeService.mapKeys(appId, LogisticsOrderInvoiceEntity.class, loi_id, loim.getExtKey(), loim.getMapToKey());
			}
		}

		if (element.getPackages()!=null){
			for (LogisticsOrderPackagesModel lop:element.getPackages()){
				if (lop.getId() != null) {
					LogisticsOrderPackages mef = StormEntity.findByID(LogisticsOrderPackages.class, lop.getId());
					if (mef != null && !mef.logisticsorder_id.equals(m.getId())) {
						throw new ApplicationException(String.format("Невозможно привязать к новому заказу {id=%d} строку заказа от другого заказу {id=%d}", m.getId(), mef.logisticsorder_id));
					}
					if (mef != null) {
						logisticsOrderPackagesExchangeService.updateElement(lop, lop.getId(), appId, userId);
						continue;
					}
				}
				lop.setLogisticsOrder_id(m.getId());
				Long lop_id = logisticsOrderPackagesExchangeService.createElement(lop, 0, appId, userId);
				if (lop_id != null && lop_id > 0)
					exchangeService.mapKeys(appId, LogisticsOrderPackagesEntity.class, lop_id, lop.getExtKey(), lop.getMapToKey());
			}
		}

		if (element.getOrder_routes()!=null){
			for (JobLeverageModel jl:element.getOrder_routes()){
				if (jl.getId() != null) {
					JobLeverage mef = StormEntity.findByID(JobLeverage.class, jl.getId());
					if (mef != null && !mef.logisticsorder_id.equals(m.getId())) {
						throw new ApplicationException(String.format("Невозможно привязать к новому заказу {id=%d} строку заказа от другого заказу {id=%d}", m.getId(), mef.logisticsorder_id));
					}
					if (mef != null) {
						jobLeverageExchangeService.updateElement(jl, jl.getId(), appId, userId);
						continue;
					}
				}
				jl.setPrimarydemand_id(m.getId());
				Long jl_id = jobLeverageExchangeService.createElement(jl, 0, appId, userId);
				if (jl_id != null && jl_id > 0)
					exchangeService.mapKeys(appId, JobComponentEntity.class, jl_id, jl.getExtKey(), jl.getMapToKey());
			}
		}

		return m.id;
	}

	@Override
	protected void updateElement(LogisticsOrderModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		LogisticsOrder m = StormEntity.findByID(LogisticsOrder.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
			setValIfAvail(mefMap.get("supplier_id"), m, element, pdMap.get("supplier_id"));
			setValIfAvail(mefMap.get("incoterm_id"), m, element, pdMap.get("incoterm_id"));
			setValIfAvail(mefMap.get("receiver_id"), m, element, pdMap.get("receiver_id"));
			setValIfAvail(mefMap.get("receiver_address_id"), m, element, pdMap.get("receiverAddress_id"));
			setValIfAvail(mefMap.get("receiver_contact_id"), m, element, pdMap.get("receiverContact_id"));
			setValIfAvail(mefMap.get("receiver_email_ids"), m, element, pdMap.get("receiverEmails_ids"));
			setValIfAvail(mefMap.get("receiver_phone_ids"), m, element, pdMap.get("receiverPhones_ids"));
			setValIfAvail(mefMap.get("shipment_name"), m, element, pdMap.get("shipmentName"));
			setValIfAvail(mefMap.get("goods_owner_id"), m, element, pdMap.get("goodsOwner_id"));
			setValIfAvail(mefMap.get("shipper_address_id"), m, element, pdMap.get("shipperAddress_id"));
			setValIfAvail(mefMap.get("shipper_contact_id"), m, element, pdMap.get("shipperContact_id"));
			setValIfAvail(mefMap.get("shipper_email_ids"), m, element, pdMap.get("shipperEmails_ids"));
			setValIfAvail(mefMap.get("shipper_phone_ids"), m, element, pdMap.get("shipperPhones_ids"));
			setValIfAvail(mefMap.get("date_ready_to_ship"), m, element, pdMap.get("dateReadyToShip"));
			setValIfAvail(mefMap.get("requested_date"), m, element, pdMap.get("requestedDate"));
			setValIfAvail(mefMap.get("funding_source_id"), m, element, pdMap.get("fundingSource_id"));
			setValIfAvail(mefMap.get("costcenter_id"), m, element, pdMap.get("costcenter_id"));
			setValIfAvail(mefMap.get("analytical_object_id"), m, element, pdMap.get("analytical_object_id"));
			setValIfAvail(mefMap.get("cashflowbidgetitem_id"), m, element, pdMap.get("cashflowbidgetitem_id"));
			setValIfAvail(mefMap.get("delivery_objective_id"), m, element, pdMap.get("deliveryObjective_id"));
			setValIfAvail(mefMap.get("projectClassification_id"), m, element, pdMap.get("projectClassification_id"));
			setValIfAvail(mefMap.get("cost_reclaim"), m, element, pdMap.get("cost_reclaim"));
			setValIfAvail(mefMap.get("hazard_class_id"), m, element, pdMap.get("hazardClass_id"));
			setValIfAvail(mefMap.get("hazardous"), m, element, pdMap.get("hazardous"));
			setValIfAvail(mefMap.get("customer_contact_id"), m, element, pdMap.get("customerContact_id"));
			setValIfAvail(mefMap.get("supplier_contract_id"), m, element, pdMap.get("supplierContract_id"));
			setValIfAvail(mefMap.get("planner_mlmnode_id"), m, element, pdMap.get("planner_mlmnode_id"));
			setValIfAvail(mefMap.get("planner_email"), m, element, pdMap.get("planner_email"));
			setValIfAvail(mefMap.get("planner_phone"), m, element, pdMap.get("planner_phone"));
			setValIfAvail(mefMap.get("planner_contact_id"), m, element, pdMap.get("planner_contact_id"));
			setValIfAvail(mefMap.get("programClassification_id"), m, element, pdMap.get("programClassification_id"));
			setValIfAvail(mefMap.get("shipper_id"), m, element, pdMap.get("shipper_id"));
			setValIfAvail(mefMap.get("logisticsorder_type_id"), m, element, pdMap.get("logisticsOrderType_id"));
			setValIfAvail(mefMap.get("insurance_id"), m, element, pdMap.get("insurance_id"));
			setValIfAvail(mefMap.get("economist_id"), m, element, pdMap.get("economist_id"));
			setValIfAvail(mefMap.get("leader_id"), m, element, pdMap.get("leader_id"));
			setValIfAvail(mefMap.get("item_id"), m, element, pdMap.get("item_id"));
			setValIfAvail(mefMap.get("date_receive"), m, element, pdMap.get("date_receive"));
			setValIfAvail(mefMap.get("date_due"), m, element, pdMap.get("date_due"));
			setValIfAvail(mefMap.get("completion_rate"), m, element, pdMap.get("completion_rate"));
			setValIfAvail(mefMap.get("status_id"), m, element, pdMap.get("status_id"));
			setValIfAvail(mefMap.get("customs"), m, element, pdMap.get("customs"));
			setValIfAvail(mefMap.get("storing"), m, element, pdMap.get("storing"));
			setValIfAvail(mefMap.get("shipment_RF"), m, element, pdMap.get("shipment_RF"));
			setValIfAvail(mefMap.get("shipment_abroad"), m, element, pdMap.get("shipment_abroad"));
			setValIfAvail(mefMap.get("is_changed"), m, element, pdMap.get("isChanged"));
			setValIfAvail(mefMap.get("deliveryBySupplier"), m, element, pdMap.get("deliveryBySupplier"));
			setValIfAvail(mefMap.get("shipmentBySupplier"), m, element, pdMap.get("shipmentBySupplier"));
			setValIfAvail(mefMap.get("shippingArea_id"), m, element, pdMap.get("shippingArea_id"));
			setValIfAvail(mefMap.get("deliveryArea_id"), m, element, pdMap.get("deliveryArea_id"));
			setValIfAvail(mefMap.get("customer_mlmnode_id"), m, element, pdMap.get("customer_mlmnode_id"));
			setValIfAvail(mefMap.get("customer_email"), m, element, pdMap.get("customer_email"));
			setValIfAvail(mefMap.get("customer_phone"), m, element, pdMap.get("customer_phone"));
			setValIfAvail(mefMap.get("fragile"), m, element, pdMap.get("fragile"));
			setValIfAvail(mefMap.get("prone_to_broke"), m, element, pdMap.get("proneToBroke"));
			setValIfAvail(mefMap.get("do_not_tilt"), m, element, pdMap.get("doNotTilt"));
			setValIfAvail(mefMap.get("stacking_control"), m, element, pdMap.get("stackingControl"));
			setValIfAvail(mefMap.get("number_stacking_tiers"), m, element, pdMap.get("numberStackingTiers"));
			setValIfAvail(mefMap.get("temperature_control"), m, element, pdMap.get("temperatureControl"));
			setValIfAvail(mefMap.get("temperature_min"), m, element, pdMap.get("temperatureMin"));
			setValIfAvail(mefMap.get("temperature_max"), m, element, pdMap.get("temperatureMax"));
			setValIfAvail(mefMap.get("shipment_name_eng"), m, element, pdMap.get("shipmentNameEng"));
			setValIfAvail(mefMap.get("cost_of_goods"), m, element, pdMap.get("cost_of_goods"));
			setValIfAvail(mefMap.get("currency_id"), m, element, pdMap.get("currency_id"));
			setValIfAvail(mefMap.get("voucherlineTotalServicesAmount"), m, element, pdMap.get("voucherlineTotalServicesAmount"));
			setValIfAvail(mefMap.get("note"), m, element, pdMap.get("note"));
			setValIfAvail(mefMap.get("leader_mlmnode_id"), m, element, pdMap.get("leader_mlmnode_id"));
			setValIfAvail(mefMap.get("leader"), m, element, pdMap.get("leader"));
			setValIfAvail(mefMap.get("leader_email"), m, element, pdMap.get("leader_email"));
			setValIfAvail(mefMap.get("leader_phone"), m, element, pdMap.get("leader_phone"));
			setValIfAvail(mefMap.get("economist_mlmnode_id"), m, element, pdMap.get("economist_mlmnode_id"));
			setValIfAvail(mefMap.get("economist_personRole_id"), m, element, pdMap.get("economist_personRole_id"));
			setValIfAvail(mefMap.get("economist_email"), m, element, pdMap.get("economist_email"));
			setValIfAvail(mefMap.get("economist_phone"), m, element, pdMap.get("economist_phone"));
			setValIfAvail(mefMap.get("date_actual_start"), m, element, pdMap.get("date_actual_start"));
			setValIfAvail(mefMap.get("date_actual_end"), m, element, pdMap.get("view_dateActualEnd"));
			setValIfAvail(mefMap.get("totalServicesAmount"), m, element, pdMap.get("totalServicesAmount"));

			// UDF
			setUDFValsIfAvail(mefMap, m, element, pdMap);

			m.checkRequiredFields(usr, locale);

			StormResult res = m.save(usr, true, false, null);
			if (!res.wasSuccessful()){
				throw new ApplicationException(res.getLastMessage());
			}

			if (element.getInvoices()!=null){
				for (LogisticsOrderInvoiceModel loi:element.getInvoices()){
					if (loi.getId() != null)
						logisticsOrderInvoiceExchangeService.updateElement(loi, loi.getId() , appId, userId);
					else {
						loi.setLogisticsOrder_id(m.getId());
						Long loi_id = logisticsOrderInvoiceExchangeService.createElement(loi, 0, appId, userId);
						if (loi_id != null && loi_id > 0)
							exchangeService.mapKeys(appId, LogisticsOrderInvoiceEntity.class, loi_id, loi.getExtKey(), loi.getMapToKey());
					}
				}
			}

			if (element.getPackages()!=null){
				for (LogisticsOrderPackagesModel lop:element.getPackages()){
					if (lop.getId() != null)
						logisticsOrderPackagesExchangeService.updateElement(lop, lop.getId() , appId, userId);
					else {
						lop.setLogisticsOrder_id(m.getId());
						Long lop_id = logisticsOrderPackagesExchangeService.createElement(lop, 0, appId, userId);
						if (lop_id != null && lop_id > 0)
							exchangeService.mapKeys(appId, LogisticsOrderPackagesEntity.class, lop_id, lop.getExtKey(), lop.getMapToKey());
					}
				}
			}

			if (element.getOrder_routes()!=null){
				for (JobLeverageModel jl:element.getOrder_routes()){
					if (jl.getId() != null)
						jobLeverageExchangeService.updateElement(jl, jl.getId() , appId, userId);
					else {
						jl.setPrimarydemand_id(m.getId());
						Long jl_id = jobLeverageExchangeService.createElement(jl, 0, appId, userId);
						if (jl_id != null && jl_id > 0)
							exchangeService.mapKeys(appId, JobComponentEntity.class, jl_id, jl.getExtKey(), jl.getMapToKey());
					}
				}
			}
		}
	}

	@Override
	protected void afterFillModelList(Long appId, EntityManager em, List<? extends EntityBase> lstE, List<? extends LogisticsOrderModel> lstM) {
		super.afterFillModelList(appId, em, lstE, lstM);
		Map<Long, LogisticsOrderModel> modelMap = lstM.stream().collect(Collectors.toMap(m->m.getId(), Function.identity()));
		List<Long> ids = new ArrayList<>(modelMap.keySet());
		Map<Long, List<LogisticsOrderInvoiceEntity>> loiEs = em.createQuery("select e from LogisticsOrderInvoiceEntity e where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
				.setParameter("ids", ids).getResultStream()
				.collect(Collectors.groupingBy((o) -> o.getLogisticsOrder().getId()));
		Map<Long, List<LogisticsOrderPackagesEntity>> lopEs = em.createQuery("select e from LogisticsOrderPackagesEntity e where e.logisticsOrder.id in (:ids)", LogisticsOrderPackagesEntity.class)
				.setParameter("ids", ids).getResultStream()
				.collect(Collectors.groupingBy((o) -> o.getLogisticsOrder().getId()));
		Map<Long, List<JobLeverage>> jls = JobLeverage.asStream(JobLeverage.class, null, null, new Search().in("logisticsorder_id", ids))
				.collect(Collectors.groupingBy((o) -> o.logisticsorder_id));

		for (EntityBase ent : lstE){
			LogisticsOrderEntity lo = (LogisticsOrderEntity)ent;
			LogisticsOrderModel loModel = modelMap.get(lo.getId());
			if (loModel != null) {
				if (loiEs.get(lo.getId()) != null) {
					List<LogisticsOrderInvoiceModel> loiMs = new ArrayList<>();
					for (LogisticsOrderInvoiceEntity loiE : loiEs.get(lo.getId())) {
						LogisticsOrderInvoiceModel loiModel = dataSource.entity2Model(loiE, LogisticsOrderInvoiceModel.class, null, null, em);
						loiModel.setLogisticsOrder_id(null); //чтобы не выводилось лишнего - они и так будут в подчиненных элементах
						loiMs.add(loiModel);
					}
					loModel.setInvoices(loiMs);
				}
				if (lopEs.get(lo.getId()) != null) {
					List<LogisticsOrderPackagesModel> lopMs = new ArrayList<>();
					for (LogisticsOrderPackagesEntity lopE : lopEs.get(lo.getId())) {
						LogisticsOrderPackagesModel lopModel = dataSource.entity2Model(lopE, LogisticsOrderPackagesModel.class, null, null, em);
						lopModel.setLogisticsOrder_id(null); //чтобы не выводилось лишнего - они и так будут в подчиненных элементах
						lopMs.add(lopModel);
					}
					loModel.setPackages(lopMs);
				}
				if (jls.get(lo.getId()) != null) {
					List<JobLeverageModel> jlMs = new ArrayList<>();
					for (JobLeverage jl : jls.get(lo.getId())) {
						JobLeverageModel jlModel = new JobLeverageModel();
						jlModel.setId(jl.id);
						jlModel.setIndex(jl.index);
						jlModel.setWaybill(jl.waybill);
						jlModel.setShipperAddress_id(jl.shipperAddress_id);
						jlModel.setReceiverAddress_id(jl.receiverAddress_id);
						jlModel.setTransportationType_id(jl.transportationType_id);
						jlModel.setShipper_id(jl.shipper_id);
						jlModel.setReceiver_id(jl.receiver_id);
						jlModel.setDate_start(jl.date_start);
						jlModel.setDate_due(jl.date_due);
						jlModel.setDate_calc_start(jl.date_calc_start);
						jlModel.setDate_calc_end(jl.date_calc_end);
						jlModel.setDate_actual_start(jl.date_actual_start);
						jlModel.setDate_actual_end(jl.date_actual_end);
						jlModel.setDate_approval_start(jl.date_approval_start);
						jlModel.setProduction_time_edit(jl.production_time_edit);
						jlModel.setStatus_id(jl.status_id);
						jlModel.setTotalServicesAmount(jl.totalServicesAmount);
						jlModel.setTotalServicesAmountBasicCurrency(jl.totalServicesAmountBasicCurrency);
						jlModel.setServiceType_id(jl.serviceType_id);
						jlModel.setPrimarydemand_id(null); //чтобы не выводилось лишнего - они и так будут в подчиненных элементах
						jlMs.add(jlModel);
					}
					loModel.setOrder_routes(jlMs);
				}
			}
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return LogisticsOrderEntity.class;
	}

	@Override
	public Class<LogisticsOrderRoot> getRootModelClass() {
		return LogisticsOrderRoot.class;
	}

	@Override
	public Class<LogisticsOrderModel> getDataClass() {
		return LogisticsOrderModel.class;
	}

}
