package com.helpdesk.integration.datacenter;

import java.util.List;

/** Point d'extension, pas encore implémenté : import depuis un outil DCIM ou un hyperviseur. */
public interface DatacenterClient {

    List<DatacenterAsset> fetchAssets();
}
