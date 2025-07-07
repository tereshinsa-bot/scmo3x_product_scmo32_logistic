package ru.rightstep.logistic.extensions;

import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_ppm.VoucherConf;
import ru.rightstep.scmo.storm.AbstractStormExtension;

public class VoucherConfLogistic extends AbstractStormExtension<VoucherConf> {

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "contractor_id":
        mef.back_filter_js = "bf().eqUnq('!is_logistic', true).endBf";
        break;
      case "contract_id":
        mef.back_filter_js = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!contractor_isLogistic', true).endBf";
        break;
    }
  }

}
