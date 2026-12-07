package org.umn.utsmap.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.umn.utsmap.data.local.dao.InvoiceDao
import org.umn.utsmap.data.local.dao.KosDao
import org.umn.utsmap.data.local.dao.LocalAccountDao
import org.umn.utsmap.data.local.dao.NotificationDao
import org.umn.utsmap.data.local.dao.RentalApplicationDao
import org.umn.utsmap.data.local.dao.RoomUnitDao
import org.umn.utsmap.data.local.entity.InvoiceEntity
import org.umn.utsmap.data.local.entity.KosEntity
import org.umn.utsmap.data.local.entity.LocalAccountEntity
import org.umn.utsmap.data.local.entity.NotificationEntity
import org.umn.utsmap.data.local.entity.RentalApplicationEntity
import org.umn.utsmap.data.local.entity.RoomUnitEntity

@Database(
    entities = [
        KosEntity::class,
        RoomUnitEntity::class,
        RentalApplicationEntity::class,
        InvoiceEntity::class,
        NotificationEntity::class,
        LocalAccountEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class KostellaDatabase : RoomDatabase() {
    abstract fun kosDao(): KosDao
    abstract fun roomUnitDao(): RoomUnitDao
    abstract fun rentalApplicationDao(): RentalApplicationDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun notificationDao(): NotificationDao
    abstract fun localAccountDao(): LocalAccountDao

    companion object {
        @Volatile
        private var INSTANCE: KostellaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE invoices ADD COLUMN durationMonths INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN phoneNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN occupationOrBusiness TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN emergencyOrBankInfo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN bio TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE invoices ADD COLUMN tenantEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE invoices ADD COLUMN applicationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE invoices ADD COLUMN monthIndex INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE invoices ADD COLUMN dueDateEpochDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notifications ADD COLUMN recipientEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE rental_applications ADD COLUMN startDateIso TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE kos ADD COLUMN latitude REAL NOT NULL DEFAULT -7.7689")
                db.execSQL("ALTER TABLE kos ADD COLUMN longitude REAL NOT NULL DEFAULT 110.3765")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_accounts ADD COLUMN profileImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE kos ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "UPDATE kos SET latitude = -7.7638, longitude = 110.3777 " +
                        "WHERE id = 1 AND ABS(latitude - (-7.7689)) < 0.0001 AND ABS(longitude - 110.3765) < 0.0001"
                )
                db.execSQL(
                    "UPDATE kos SET latitude = -7.7621, longitude = 110.3712 " +
                        "WHERE id = 2 AND ABS(latitude - (-7.7689)) < 0.0001 AND ABS(longitude - 110.3765) < 0.0001"
                )
                db.execSQL(
                    "UPDATE kos SET latitude = -7.7567, longitude = 110.3749 " +
                        "WHERE id = 3 AND ABS(latitude - (-7.7689)) < 0.0001 AND ABS(longitude - 110.3765) < 0.0001"
                )
                db.execSQL(
                    "UPDATE kos SET latitude = -7.7729, longitude = 110.3842 " +
                        "WHERE id = 4 AND ABS(latitude - (-7.7689)) < 0.0001 AND ABS(longitude - 110.3765) < 0.0001"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rental_applications ADD COLUMN ktpImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE invoices ADD COLUMN paymentProofUri TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): KostellaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KostellaDatabase::class.java,
                    "kostella_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
