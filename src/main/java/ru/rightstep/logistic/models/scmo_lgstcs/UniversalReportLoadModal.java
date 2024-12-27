package ru.rightstep.logistic.models.scmo_lgstcs;

import com.google.common.collect.Lists;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.bgtasks.BackgroundProcessManager;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_lgstcs.bgtasks.UniversalReportLoad;
import ru.rightstep.logistic.models.scmo_lgstcs.bgtasks.UniversalReportLoadConfig;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IScmoSecurity;
import ru.rightstep.scmo.components.services.IScmoSecurityDumpLoadService;
import ru.rightstep.scmo.models.scmo_adm.AuthoritiesGroup;
import ru.rightstep.scmo.models.scmo_adm.AuthoritiesGroupLoadModal;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.utils.CacheTools;

import java.util.List;

@StormLang(ru = "Универсальный отчет", en = "Universal report")
public class UniversalReportLoadModal extends StormEntityModal<Long> {

  public static final String ACTION = "execute";
  public static final String ACTION_RU = "Выполнить";

  @StormColumn(orderNum=10)
  @StormLang(ru="Период (дней)", en="Period (days)")
  @StormValidator(valGT = 0)
  public Integer periodDays = 1;

  @Override
  protected Long convertParentData(StormEntity parentRec) {
    return null;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
            new StormAction<UniversalReportLoadModal>(ACTION, ACTION_RU){

              @Override
              protected ResponseEntity<?> execute(UniversalReportLoadModal model, UserBase usr) {
                BackgroundProcessManager bpm = BackgroundProcessManager.getInstance();
                UniversalReportLoad proc = new UniversalReportLoad();
                UniversalReportLoadConfig config = new UniversalReportLoadConfig();
                config.periodDays = model.periodDays;
                proc.setConfig(config);
                bpm.submit(proc);
                return BaseController.ok();
              }
            }
    );
  }
}
