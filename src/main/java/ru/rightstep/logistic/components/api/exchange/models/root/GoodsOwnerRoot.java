package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.GoodsOwnerModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class GoodsOwnerRoot extends AbstractRootModel<GoodsOwnerModel> {

  public static final String NAME = "GoodsOwner";

  @XmlElement(name="goods_owner")
  private List<GoodsOwnerModel> data;

  public List<GoodsOwnerModel> getData() {
    return data;
  }

  public void setData(List<GoodsOwnerModel> data) {
    this.data = data;
  }
}
