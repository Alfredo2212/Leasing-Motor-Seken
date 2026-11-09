import type { GuideBlock, GuideSection } from './types'
import styles from '../pages/bantuan/BantuanPage.module.css'

function BlockView({ block }: { block: GuideBlock }) {
  switch (block.type) {
    case 'p':
      return <p className={styles.blockP}>{block.text}</p>
    case 'note':
      return <p className={styles.blockNote}>{block.text}</p>
    case 'ul':
      return (
        <ul className={styles.blockList}>
          {block.items.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      )
    case 'ol':
      return (
        <ol className={styles.blockList}>
          {block.items.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ol>
      )
    case 'table':
      return (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                {block.headers.map((h) => (
                  <th key={h}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {block.rows.map((row) => (
                <tr key={row.join('|')}>
                  {row.map((cell, i) => (
                    <td key={`${block.headers[i] ?? i}-${cell}`}>{cell}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )
    default:
      return null
  }
}

export function GuideBody({ sections }: { sections: GuideSection[] }) {
  return (
    <div className={styles.guideBody}>
      {sections.map((section) => (
        <section key={section.id} id={section.id} className={styles.guideSection}>
          <h3 className={styles.sectionTitle}>{section.title}</h3>
          <div className={styles.sectionBlocks}>
            {section.blocks.map((block, idx) => (
              <BlockView key={`${section.id}-${idx}`} block={block} />
            ))}
          </div>
        </section>
      ))}
    </div>
  )
}
