package ru.rightstep.logistic.components.api.exchange.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.ContractorLogisticModel;
import ru.rightstep.logistic.components.api.exchange.models.root.ContractorLogisticRoot;
import ru.rightstep.scmo.components.api.exchange.impl.ContractorExchangeService;
import ru.rightstep.scmo.components.api.exchange.models.ContractorModel;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorRoot;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;

@Service(ContractorLogisticRoot.NAME)
@OverrideBean(ContractorRoot.NAME)
public class ContractorLogisticExchangeService extends ContractorExchangeService {

	@Override
	public Class<ContractorLogisticModel> getExtendedDataClass() {
		return ContractorLogisticModel.class;
	}

	@Override
	protected Long createElement(ContractorModel element, int index, Long appId, Long userId) throws Exception {
		Long id = super.createElement(element, index, appId, userId);
		setExtContractor(element, id, appId, userId);
		return id;
	}

	@Override
	protected void updateElement(ContractorModel element, Long id, Long appId, Long userId) throws Exception {
		super.updateElement(element, id, appId, userId);
		setExtContractor(element, id, appId, userId);
	}

	private void setExtContractor(ContractorModel element, Long id, Long appId, Long userId) {
		if (id != null) {
			User usr = User.findByIDRO(User.class, userId);
			StormCache.remove(Contractor.class, id);
			Contractor contractor = Contractor.findByID(Contractor.class, id);
			ContractorLogisticModel customElement = (ContractorLogisticModel) element;
			if (customElement.getHolding_id() != null) {
				contractor.externalCols.put("holding_id", customElement.getHolding_id());
			}
			if (customElement.getResponsible_id() != null) {
				contractor.externalCols.put("responsible_id", customElement.getResponsible_id());
			}
			if (customElement.getDateOff() != null) {
				contractor.externalCols.put("date_off", customElement.getDateOff());
			}
			if (customElement.getSupplierCode() != null) {
				contractor.externalCols.put("supplier_code", customElement.getSupplierCode());
			}
			StormResult res = contractor.save(usr, true, false, null);
			if (!res.wasSuccessful()) {
				throw new ApplicationException(res.getLastMessage());
			}
		}
	}
}
