package edu.ewubd.app084;
/*
	- Change the class name and DBname, table name, and the attributes name according to the Lecture Summary app
	- Complete all functions (insert, update, ...) considering all attributes
*/


import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class BloodGroupsDB extends SQLiteOpenHelper {

	public BloodGroupsDB(Context context) {

		super(context, "BloodGroups.db", null, 1);
	}
	@Override
	public void onCreate(SQLiteDatabase db) {
		System.out.println("DB@OnCreate");
		String sql = "CREATE TABLE blood_group  ("
								+ "ID TEXT PRIMARY KEY,"
								+ "name TEXT,"
								+ "phone TEXT,"
								+ "email TEXT,"
								+ "location TEXT,"
								+ "grp TEXT,"
								+ "type INT"
								+ ")";
		db.execSQL(sql);
	}
	@Override
	public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
		System.out.println("Write code to modify database schema here");
		// db.execSQL("ALTER table my_table  ......");
		// db.execSQL("CREATE TABLE  ......");
	}
	public void insertBloodGroup(String ID, String name,String phone,String email,String location,String grp,int type) {
		SQLiteDatabase db = this.getWritableDatabase();
		ContentValues cols = new ContentValues();
		cols.put("ID", ID);
		cols.put("name", name);
		cols.put("phone", phone);
		cols.put("email", email);
		cols.put("grp", grp);
		cols.put("type", type);
		cols.put("location", location);
		db.insert("blood_group", null ,  cols);
		db.close();
	}
	public void updateBloodGroup(String ID, String name,String phone,String email,String location,String grp,int type) {
		SQLiteDatabase db = this.getWritableDatabase();
		ContentValues cols = new ContentValues();
		//cols.put("ID", ID);
		cols.put("name", name);
		cols.put("phone", phone);
		cols.put("email", email);
		cols.put("grp", grp);
		cols.put("type", type);
		cols.put("location", location);
  		db.update("blood_group", cols, "ID=?", new String[ ] {ID} );
		db.close();
	}
	public void deleteBloodGroup(String ID) {
		SQLiteDatabase db = this.getWritableDatabase();
  		db.delete("blood_group", "ID=?", new String[ ] {ID} );
		db.close();
	}
	public Cursor selectBloodGroup(String query) {
		SQLiteDatabase db = this.getWritableDatabase();
		Cursor res = null;
		try {
			res = db.rawQuery(query, null);
		} catch (Exception e){
			e.printStackTrace();
		}
		return res;
	}
}