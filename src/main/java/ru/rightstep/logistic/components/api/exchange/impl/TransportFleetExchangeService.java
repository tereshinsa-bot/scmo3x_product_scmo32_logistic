package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.TransportFleetModel;
import ru.rightstep.logistic.components.api.exchange.models.root.TransportFleetRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportFleetEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportFleet;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сервис загрузки Транспорт
 */
@Service(TransportFleetRoot.NAME)
public class TransportFleetExchangeService extends AbstractObjectExchangeService<TransportFleetRoot, TransportFleetModel> {

  @Override
  protected Long createElement(TransportFleetModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

    TransportFleet m = new TransportFleet();
    m.str_code = element.getCode();
    m.name = element.getName();
    m.description = element.getDescription();
    if (element.getObsoleted() != null) m.obsoleted = element.getObsoleted();
    m.contractor_id = element.getContractor_id();
    m.stateNumber = element.getStateNumber();
    m.vrc = element.getVrc();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
    return m.id;
  }

  @Override
  protected void updateElement(TransportFleetModel element, Long id, Long appId, Long userId) throws Exception {
    TransportFleet m = StormEntity.findByID(TransportFleet.class, id);
    if (m == null) {
      return;
    }

    User usr = StormEntity.findByID(User.class, userId);
    Locale locale = Locale.getDefault();

    List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
    Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

    Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

    setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
    setValIfAvail(mefMap.get("name"), m, element, pdMap.get("name"));
    setValIfAvail(mefMap.get("description"), m, element, pdMap.get("description"));
    setValIfAvail(mefMap.get("obsoleted"), m, element, pdMap.get("obsoleted"));
    setValIfAvail(mefMap.get("contractor_id"), m, element, pdMap.get("contractor_id"));
    setValIfAvail(mefMap.get("stateNumber"), m, element, pdMap.get("stateNumber"));
    setValIfAvail(mefMap.get("vrc"), m, element, pdMap.get("vrc"));

    m.checkRequiredFields(usr, locale);

    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()){
      throw new ApplicationException(res);
    }
  }

  @Override
  public Class<TransportFleetRoot> getRootModelClass() {
    return TransportFleetRoot.class;
  }

  @Override
  public Class<TransportFleetModel> getDataClass() {
    return TransportFleetModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return TransportFleetEntity.class;
  }
}
