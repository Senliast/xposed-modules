package com.senliast.updatesmanagerextended;

import android.os.IBinder;
import android.os.Parcel;

public class XposedData {
    public static final int TRANSACTION_CODE_XPOSED_PART_VERSION_CODE = 1000;

    public static Integer getIntValueFromXposed(int transactionCode) {
        try {
            IBinder binder = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "package");

            if (binder == null) return null;

            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken("android.content.pm.IPackageManager");
                boolean ok = binder.transact(transactionCode, data, reply, 0);
                if (!ok) return null;

                reply.readException();
                return reply.readInt();
            } finally {
                data.recycle();
                reply.recycle();
            }
        } catch (Exception e) {
            return null;
        }
    }
}