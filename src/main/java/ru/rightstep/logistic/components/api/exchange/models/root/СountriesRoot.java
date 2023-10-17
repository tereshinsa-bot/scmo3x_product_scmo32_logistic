package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.СountriesModel;
import ru.rightstep.scmo.components.api.exchange.models.CurrencyModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class СountriesRoot extends AbstractRootModel<СountriesModel> {
  public static final String NAME = "Сountries";

  @XmlElement(name="countries")
  private List<СountriesModel> data;

  public List<СountriesModel> getData() {
    return data;
  }

  public void setData(List<СountriesModel> data) {
    this.data = data;
  }

}
