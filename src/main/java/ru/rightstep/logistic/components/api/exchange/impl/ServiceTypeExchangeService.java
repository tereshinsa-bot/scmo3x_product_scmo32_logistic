package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.ServiceTypeModel;
import ru.rightstep.logistic.components.api.exchange.models.root.ServiceTypeRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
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

@Service(ServiceTypeRoot.NAME)
public class ServiceTypeExchangeService extends AbstractObjectExchangeService<ServiceTypeRoot, ServiceTypeModel> {

  @Override
  protected Long createElement(ServiceTypeModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();
    checkElement(element, locale);

    ServiceType rec = new ServiceType();
    rec.str_code = element.getCode();
    rec.name = element.getName();
    rec.description = element.getDescription();
    if (element.getLeverageType() != null) {
      rec.leverageType = element.getLeverageType();
    }
    if (element.getObsoleted() != null) {
      rec.obsoleted = element.getObsoleted();
    }

    // UDF
    setUDFVals(element, rec);

    User usr = StormEntity.findByIDRO(User.class, userId);
    StormResult res = rec.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    return rec.id;
  }

  @Override
  protected void updateElement(ServiceTypeModel element, Long id, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();
    ServiceType rec = StormEntity.findByID(ServiceType.class, id);
    if (rec != null) {
      User usr = StormEntity.findByIDRO(User.class, userId);
      List<MetaEntityField> mefs = StormEntity.getEntityColumns(rec.getClass(), usr, rec.id, null, null);
      Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef -> mef.field_name, Function.identity()));
      Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

      setValIfAvail(mefMap.get("str_code"), rec, element, pdMap.get("code"));
      setValIfAvail(mefMap.get("name"), rec, element, pdMap.get("name"));
      setValIfAvail(mefMap.get("description"), rec, element, pdMap.get("description"));
      setValIfAvail(mefMap.get("leverageType"), rec, element, pdMap.get("leverageType"));
      setValIfAvail(mefMap.get("obsoleted"), rec, element, pdMap.get("obsoleted"));

      // UDF
      setUDFValsIfAvail(mefMap, rec, element, pdMap);

      rec.checkRequiredFields(usr, locale);

      StormResult res = rec.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  private void checkElement(ServiceTypeModel element, Locale locale) throws Exception {
    if (StringUtils.isBlank(element.getCode())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"str_code"}, locale));
    }

    if (StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return ServiceTypeEntity.class;
  }

  @Override
  public Class<ServiceTypeRoot> getRootModelClass() {
    return ServiceTypeRoot.class;
  }

  @Override
  public Class<ServiceTypeModel> getDataClass() {
    return ServiceTypeModel.class;
  }

}
