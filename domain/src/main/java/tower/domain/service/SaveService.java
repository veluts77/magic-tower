package tower.domain.service;

import tower.domain.data.SaveData;

public interface SaveService {

    void save(SaveData data);

    SaveData load();

    boolean exists();

    void delete();
}
