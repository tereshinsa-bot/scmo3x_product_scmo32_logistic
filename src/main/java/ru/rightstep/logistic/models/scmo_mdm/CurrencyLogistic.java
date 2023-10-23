package ru.rightstep.logistic.models.scmo_mdm;

import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.storm.AbstractStormExtension;

public class CurrencyLogistic extends AbstractStormExtension<Currency> {

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "name":
        mef.use_in_single_string = false;
        break;
      case "code_en":
        mef.use_in_single_string = true;
        break;
    }
  }

}
