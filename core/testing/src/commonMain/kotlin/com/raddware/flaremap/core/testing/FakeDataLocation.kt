package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.DataPlace

/** [DataLocation] for tests: the [place] it is given. */
public class FakeDataLocation(override val place: DataPlace = DataPlace.PhoneOnly) : DataLocation
