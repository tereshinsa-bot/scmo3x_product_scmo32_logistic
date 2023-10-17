package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.root.СountriesRoot;
import ru.rightstep.logistic.components.api.exchange.models.СountriesModel;
import ru.rightstep.logistic.domain.entity.lgstcs.СountriesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Сountries;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.Locale;

/** Сервис загрузки стран */
@Service(СountriesRoot.NAME)
public class СountriesExchangeService extends AbstractObjectExchangeService<СountriesRoot, СountriesModel> {

  @Override
  protected Long createElement(СountriesModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();
    checkElement(element, locale);
    Сountries rec = new Сountries();
    rec.codeСountry = element.getCodeСountry();
    rec.name = element.getName();
    rec.fullName = element.getFullName();
    rec.enName = element.getEnName();
    rec.alpha2Code = element.getAlpha2Code();
    rec.alpha3Code = element.getAlpha3Code();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = rec.save(usr, true, false, null);
    if(!res.wasSuccessful()){
      throw new ApplicationException(res.getLastMessage());
    }

    return rec.id;
  }

  protected void checkElement(СountriesModel element, Locale locale) throws Exception {
    if(element.getCodeСountry() == null) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"codeСountry"}, locale));
    }

    if(StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

    if(StringUtils.isBlank(element.getAlpha2Code())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"alpha2Code"}, locale));
    }

    if(StringUtils.isBlank(element.getAlpha3Code())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"alpha3Code"}, locale));
    }
  }

  @Override
  public Class<СountriesRoot> getRootModelClass() { return СountriesRoot.class; }

  @Override
  public Class<СountriesModel> getDataClass() { return СountriesModel.class; }

  @Override
  public Class<? extends EntityBase> getEntityClass() { return СountriesEntity.class; }

}
