package ru.rightstep.logistic.models.scmo_lgstcs;

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.PropertyCodesEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;

@StormLang(ru = "Коды имущества", en = "Property codes")
public class PropertyCodes extends StormEntityJPADict<PropertyCodesEntity> {

  @StormColumn(orderNum = 50)
  @StormLang(ru = "По умолчанию", en = "Default value")
  @StormJPA("defaultValue")
  public Boolean default_value = false;

  @Override
  public void validateBeforeSave(PropertyCodesEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (this.default_value) {
      List<PropertyCodes> accounts = PropertyCodes.asList(PropertyCodes.class);
      accounts.forEach(account -> {
        account.default_value = false;
        StormResult res = account.save(null, true, true, null);
        if(!res.wasSuccessful()){
          throw new ApplicationException(res);
        }
      });
    }
  }
}
