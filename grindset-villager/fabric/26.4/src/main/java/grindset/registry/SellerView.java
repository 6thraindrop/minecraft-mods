package grindset.registry;

import java.util.List;

/** 등록소의 명단과 거래를 보여 주는 화면. {@link RegistryViewPayload}를 받는다. */
public interface SellerView {
	List<Seller> sellers();

	void setSellers(List<Seller> sellers);
}
