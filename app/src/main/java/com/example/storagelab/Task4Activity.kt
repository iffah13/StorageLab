
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask4Binding

class Task4Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask4Binding

    private val prefs by lazy {
        getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }

    private fun show(msg: String) {
        b.tvOutput.append("\n$msg")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        b = ActivityTask4Binding.inflate(layoutInflater)
        setContentView(b.root)

        // SAVE using apply()
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0

            prefs.edit()
                .putString("name", name)
                .putInt("age", age)
                .apply()

            show("Saved (apply): $name, $age")
        }

        // LOAD saved data
        b.btnLoad.setOnClickListener {
            val name = prefs.getString("name", "")
            val age = prefs.getInt("age", 0)

            show("Loaded: name=$name, age=$age")

            prefs.all.forEach { (key, value) ->
                show("$key = $value (${value?.javaClass?.simpleName})")
            }
        }

        // COMMIT
        b.btnCommit.setOnClickListener {
            val name = b.etName.text.toString()

            val ok = prefs.edit()
                .putString("name", name)
                .commit()

            show("commit succeeded = $ok")
        }

        // CLEAR ALL DATA
        b.btnClear.setOnClickListener {
            prefs.edit().clear().apply()
            show("All preferences cleared")
        }
    }
}
