package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderTypeModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class LogisticsOrderTypeRoot extends AbstractRootModel<LogisticsOrderTypeModel> {
  public static final String NAME = "LogisticsOrderType";

  @XmlElement(name="logisticsOrderTypes")
  private List<LogisticsOrderTypeModel> data;

  public List<LogisticsOrderTypeModel> getData() {
    return data;
  }

  public void setData(List<LogisticsOrderTypeModel> data) {
    this.data = data;
  }

}
