package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.utils.BlockAddResult
import com.huanchengfly.tieba.post.utils.BlockManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class BlockListViewModel : ViewModel() {
    val rules = BlockManager.rules
    private val feedback = Channel<Int>(Channel.BUFFERED)
    val events = feedback.receiveAsFlow()

    fun save(block: Block) {
        viewModelScope.launch {
            feedback.send(
                when (BlockManager.addRule(block)) {
                    BlockAddResult.Added -> if (block.id == 0L) R.string.toast_add_success else R.string.block_rule_edited
                    BlockAddResult.AlreadyExists -> R.string.block_rule_exists
                    BlockAddResult.Failed -> R.string.block_rule_save_failed
                }
            )
        }
    }

    fun delete(block: Block) {
        viewModelScope.launch {
            val message = try {
                BlockManager.removeBlock(block.id)
                R.string.toast_delete_success
            } catch (_: SQLException) {
                R.string.block_rule_save_failed
            }
            feedback.send(message)
        }
    }
}
