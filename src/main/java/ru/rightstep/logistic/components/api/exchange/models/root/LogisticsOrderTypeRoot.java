package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderTypeModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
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
