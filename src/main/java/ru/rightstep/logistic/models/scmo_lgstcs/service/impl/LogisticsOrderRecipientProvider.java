package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_sys.CreateObjectMessageModal;
import ru.rightstep.scmo.models.scmo_sys.service.IRecipientProvider;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service(LogisticsOrderRecipientProvider.BEAN_NAME)
public class LogisticsOrderRecipientProvider extends ServiceCommon implements IRecipientProvider {
	protected final static String BEAN_NAME = "LogisticsOrderRecipientProvider";

	@Override
	public void updateLang() {
		LangRU.put(BEAN_NAME, "Участники заявки", "Order participants");
	}

	@Override
	public List<MetaEntityField> getExtraCols(CreateObjectMessageModal modal) {
		return null;
	}

	@Override
	public List<Long> getUserIds(CreateObjectMessageModal modal) {
		LogisticsOrder o = StormEntity.findByID(LogisticsOrder.class, modal.objectId);
		return Arrays.asList(o.changed_by);
	}

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return c!=null && LogisticsOrder.class.isAssignableFrom(c);
	}
}
